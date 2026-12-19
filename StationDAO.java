import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for Station. */
public class StationDAO {
    public boolean addStation(Station station) throws SQLException {
        requireStation(station);
        String sql = "INSERT INTO stations (station_id, station_code, station_name, station_type) VALUES (?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, station.getStationID());
            ps.setString(2, station.getStationCode());
            ps.setString(3, station.getStationName());
            ps.setString(4, station.getStationType().name());
            return ps.executeUpdate() == 1;
        }
    }

    public List<Station> getAllStations() throws SQLException {
        List<Station> result = new ArrayList<>();
        String sql = "SELECT station_id, station_code, station_name, station_type FROM stations ORDER BY station_id";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(mapStation(rs));
        }
        return result;
    }

    public Station getStationByID(int stationID) throws SQLException {
        String sql = "SELECT station_id, station_code, station_name, station_type FROM stations WHERE station_id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationID);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStation(rs) : null;
            }
        }
    }

    public Station getStationByCode(String stationCode) throws SQLException {
        String sql = "SELECT station_id, station_code, station_name, station_type FROM stations WHERE station_code = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, stationCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapStation(rs) : null;
            }
        }
    }

    public boolean updateStation(Station station) throws SQLException {
        requireStation(station);
        String sql = "UPDATE stations SET station_code = ?, station_name = ?, station_type = ? WHERE station_id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, station.getStationCode());
            ps.setString(2, station.getStationName());
            ps.setString(3, station.getStationType().name());
            ps.setInt(4, station.getStationID());
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns false if the ID does not exist; SQL errors include FK restrictions. */
    public boolean deleteStation(int stationID) throws SQLException {
        String sql = "DELETE FROM stations WHERE station_id = ?";
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, stationID);
            return ps.executeUpdate() == 1;
        }
    }

    static Station mapStation(ResultSet rs) throws SQLException {
        try {
            return new Station(rs.getInt("station_id"), rs.getString("station_code"),
                    rs.getString("station_name"),
                    Station.StationType.valueOf(rs.getString("station_type")));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Invalid station data stored in the database.", e);
        }
    }

    private static void requireStation(Station station) {
        if (station == null) throw new IllegalArgumentException("Station cannot be null.");
    }
}
