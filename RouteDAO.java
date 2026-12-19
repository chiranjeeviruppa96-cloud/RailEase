import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Database operations for routes, ordered route stations, and generated segments. */
public class RouteDAO {

    /** One persisted route-station row: the station and its cumulative distance. */
    private record StationRow(int stationID, double cumulativeDistance) { }

    /**
     * Insert or update a route and persist its current ordered stations/segments.
     * Allows an unfinished route (fewer than two stations).
     *
     * Only what actually changed is written:
     *  - unchanged route            -> nothing is rewritten (safe even when bookings exist)
     *  - stations appended at end   -> only the new station/segment rows are inserted
     *  - anything else              -> the route structure is rewritten from scratch
     *
     * The last case is refused by SQLite's foreign keys once seat allocations refer to
     * the route's segments, which is exactly the protection we want for booked routes.
     */
    public boolean saveRoute(Route route) throws SQLException {
        if (route == null) throw new IllegalArgumentException("Route cannot be null.");
        // completeRoute() is idempotent: unchanged segments keep their identity.
        if (route.getStations().size() >= 2) route.completeRoute();

        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                upsertRouteRow(c, route);

                List<StationRow> wanted = describeStations(route);
                List<StationRow> stored = readStoredStations(c, route.getRouteID());
                int storedSegments = countStoredSegments(c, route.getRouteID());

                boolean storedIsPrefix = stored.size() <= wanted.size()
                        && wanted.subList(0, stored.size()).equals(stored)
                        && storedSegments == Math.max(0, stored.size() - 1);

                if (!storedIsPrefix) {
                    // Structural change: rebuild the route from scratch.
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM segments WHERE route_id = ?")) {
                        ps.setInt(1, route.getRouteID());
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM route_stations WHERE route_id = ?")) {
                        ps.setInt(1, route.getRouteID());
                        ps.executeUpdate();
                    }
                    stored = new ArrayList<>();
                    storedSegments = 0;
                }

                insertStations(c, route.getRouteID(), wanted, stored.size());
                if (route.getStations().size() >= 2) {
                    insertSegments(c, route, storedSegments);
                }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public boolean addRoute(Route route) throws SQLException {
        if (route == null) throw new IllegalArgumentException("Route cannot be null.");
        if (route.getStations().size() < 2)
            throw new IllegalArgumentException("A route must contain at least two stations.");
        route.completeRoute();

        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO routes(route_id, route_name) VALUES(?, ?)")) {
                    ps.setInt(1, route.getRouteID());
                    ps.setString(2, route.getRouteName());
                    ps.executeUpdate();
                }
                insertStations(c, route.getRouteID(), describeStations(route), 0);
                insertSegments(c, route, 0);
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /**
     * Returns the route with this ID. The application-wide cached instance is reused
     * when there is one, so trains, the route screen and the booking engine all share
     * ONE Route (and therefore the same Segment objects the seat allocations refer to).
     */
    public Route getRouteByID(int routeID) throws SQLException {
        for (Route cached : RailEaseData.getRoutes()) {
            if (cached.getRouteID() == routeID) return cached;
        }
        try (Connection c = DatabaseManager.getConnection()) {
            return loadRoute(c, routeID);
        }
    }

    /** Always reads fresh Route objects from SQLite (used to (re)fill the shared cache). */
    public List<Route> getAllRoutes() throws SQLException {
        List<Route> routes = new ArrayList<>();
        String sql = "SELECT route_id FROM routes ORDER BY route_id";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Route route = loadRoute(c, rs.getInt("route_id"));
                if (route != null) routes.add(route);
            }
        }
        return routes;
    }

    public boolean updateRouteName(int routeID, String routeName) throws SQLException {
        if (routeName == null || routeName.isBlank())
            throw new IllegalArgumentException("Route name cannot be empty.");
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE routes SET route_name = ? WHERE route_id = ?")) {
            ps.setString(1, routeName.trim());
            ps.setInt(2, routeID);
            return ps.executeUpdate() == 1;
        }
    }

    /** Deleting a route is rejected by SQLite if trains still use it. */
    public boolean deleteRoute(int routeID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM segments WHERE route_id = ?")) {
                    ps.setInt(1, routeID);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM route_stations WHERE route_id = ?")) {
                    ps.setInt(1, routeID);
                    ps.executeUpdate();
                }
                int changed;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM routes WHERE route_id = ?")) {
                    ps.setInt(1, routeID);
                    changed = ps.executeUpdate();
                }
                c.commit();
                return changed == 1;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void upsertRouteRow(Connection c, Route route) throws SQLException {
        String sql = "INSERT INTO routes(route_id, route_name) VALUES(?, ?) "
                + "ON CONFLICT(route_id) DO UPDATE SET route_name=excluded.route_name";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, route.getRouteID());
            ps.setString(2, route.getRouteName());
            ps.executeUpdate();
        }
    }

    private List<StationRow> describeStations(Route route) {
        List<StationRow> rows = new ArrayList<>();
        for (Map.Entry<Station, Double> entry : route.getStations().entrySet()) {
            rows.add(new StationRow(entry.getKey().getStationID(), entry.getValue()));
        }
        return rows;
    }

    private List<StationRow> readStoredStations(Connection c, int routeID) throws SQLException {
        List<StationRow> rows = new ArrayList<>();
        String sql = "SELECT station_id, cumulative_distance FROM route_stations "
                + "WHERE route_id = ? ORDER BY station_order";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, routeID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new StationRow(rs.getInt("station_id"), rs.getDouble("cumulative_distance")));
                }
            }
        }
        return rows;
    }

    private int countStoredSegments(Connection c, int routeID) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM segments WHERE route_id = ?")) {
            ps.setInt(1, routeID);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Inserts rows[firstNewIndex ..] using the list position as station_order. */
    private void insertStations(Connection c, int routeID, List<StationRow> rows, int firstNewIndex) throws SQLException {
        if (firstNewIndex >= rows.size()) return;
        String sql = "INSERT INTO route_stations(route_id, station_id, station_order, cumulative_distance) VALUES(?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int order = firstNewIndex; order < rows.size(); order++) {
                ps.setInt(1, routeID);
                ps.setInt(2, rows.get(order).stationID());
                ps.setInt(3, order);
                ps.setDouble(4, rows.get(order).cumulativeDistance());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Inserts every segment whose ID is greater than {@code alreadyStored}. */
    private void insertSegments(Connection c, Route route, int alreadyStored) throws SQLException {
        String sql = "INSERT INTO segments(route_id, segment_id, from_station_id, to_station_id, distance) VALUES(?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            boolean any = false;
            for (Segment segment : route.getSegments()) {
                if (segment.getSegmentID() <= alreadyStored) continue;
                ps.setInt(1, route.getRouteID());
                ps.setInt(2, segment.getSegmentID());
                ps.setInt(3, segment.getFromStation().getStationID());
                ps.setInt(4, segment.getToStation().getStationID());
                ps.setDouble(5, segment.getDistance());
                ps.addBatch();
                any = true;
            }
            if (any) ps.executeBatch();
        }
    }

    private Route loadRoute(Connection c, int routeID) throws SQLException {
        String sql = "SELECT route_id, route_name FROM routes WHERE route_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, routeID);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;

                // The constructor consumes an auto ID; adoptPersistedID() puts the counter
                // back so reloading routes does not inflate future route IDs.
                int counterBefore = PersistenceHelper.readCounter(Route.class, "nextRouteID");
                Route route = new Route(rs.getString("route_name"));
                PersistenceHelper.adoptPersistedID(route, "routeID", rs.getInt("route_id"),
                        Route.class, "nextRouteID", counterBefore);

                String stationSql = "SELECT station_id, cumulative_distance FROM route_stations WHERE route_id = ? ORDER BY station_order";
                try (PreparedStatement stationPs = c.prepareStatement(stationSql)) {
                    stationPs.setInt(1, routeID);
                    try (ResultSet stationRs = stationPs.executeQuery()) {
                        while (stationRs.next()) {
                            Station station = findStation(stationRs.getInt("station_id"));
                            try {
                                route.addStation(station, stationRs.getDouble("cumulative_distance"));
                            } catch (IllegalArgumentException e) {
                                throw new SQLException("Route " + routeID + " contains invalid station data: "
                                        + e.getMessage(), e);
                            }
                        }
                    }
                }
                route.completeRoute();
                return route;
            }
        }
    }

    /**
     * Reuse the exact Station object used by the GUI's station selectors. Station does
     * not override equals(), so two objects with the same ID are NOT interchangeable
     * when Route.getDistance(Station) looks them up in its map.
     */
    private Station findStation(int stationID) throws SQLException {
        for (Station cached : RailEaseData.getStations()) {
            if (cached.getStationID() == stationID) return cached;
        }
        // Fallback for DAO use outside the normal application start-up flow.
        Station station = new StationDAO().getStationByID(stationID);
        if (station == null)
            throw new SQLException("A route references a station that does not exist: " + stationID);
        return station;
    }
}
