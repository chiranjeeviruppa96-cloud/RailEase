import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * One-time migration for databases created by the earlier RailEase initializer.
 * Make a copy of data/railease.db before running this class.
 */
public class DatabaseMigration {
    private DatabaseMigration() {}

    public static void migrate() throws SQLException {
        try (Connection c = DatabaseManager.getConnection(); Statement s = c.createStatement()) {
            boolean hasSegments = tableExists(c, "segments");
            boolean hasAllocations = tableExists(c, "seat_allocations");
            if (!hasSegments || !hasAllocations) {
                System.out.println("Legacy segment/allocation tables not found; migration skipped.");
                return;
            }

            boolean hasAge = columnExists(c, "passengers", "age");
            boolean hasGender = columnExists(c, "passengers", "gender");
            boolean hasRouteID = columnExists(c, "seat_allocations", "route_id");

            // Disable FK checks before beginning the rebuild; re-enable after commit.
            s.execute("PRAGMA foreign_keys = OFF");
            c.setAutoCommit(false);
            try {
                if (!hasAge) s.execute("ALTER TABLE passengers ADD COLUMN age INTEGER NOT NULL DEFAULT 18");
                if (!hasGender) s.execute("ALTER TABLE passengers ADD COLUMN gender TEXT NOT NULL DEFAULT 'MALE'");

                s.execute("DROP TABLE IF EXISTS seat_allocations_migration_backup");
                if (hasRouteID) {
                    s.execute("CREATE TABLE seat_allocations_migration_backup AS SELECT allocation_id, reservation_id, train_id, coach_id, seat_id, route_id, segment_id FROM seat_allocations");
                } else {
                    s.execute("CREATE TABLE seat_allocations_migration_backup AS SELECT sa.allocation_id, sa.reservation_id, sa.train_id, sa.coach_id, sa.seat_id, t.route_id, sa.segment_id FROM seat_allocations sa JOIN trains t ON t.train_id = sa.train_id");
                }
                s.execute("DROP TABLE seat_allocations");
                s.execute("DROP TABLE IF EXISTS segments_migration_new");
                s.execute("CREATE TABLE segments_migration_new (route_id INTEGER NOT NULL, segment_id INTEGER NOT NULL, from_station_id INTEGER NOT NULL, to_station_id INTEGER NOT NULL, distance REAL NOT NULL, PRIMARY KEY(route_id, segment_id), FOREIGN KEY(route_id) REFERENCES routes(route_id), FOREIGN KEY(from_station_id) REFERENCES stations(station_id), FOREIGN KEY(to_station_id) REFERENCES stations(station_id), UNIQUE(route_id, from_station_id, to_station_id))");
                s.execute("INSERT INTO segments_migration_new(route_id, segment_id, from_station_id, to_station_id, distance) SELECT route_id, segment_id, from_station_id, to_station_id, distance FROM segments");
                s.execute("DROP TABLE segments");
                s.execute("ALTER TABLE segments_migration_new RENAME TO segments");
                s.execute("CREATE TABLE seat_allocations (allocation_id INTEGER PRIMARY KEY AUTOINCREMENT, reservation_id INTEGER NOT NULL, train_id INTEGER NOT NULL, coach_id INTEGER NOT NULL, seat_id INTEGER NOT NULL, route_id INTEGER NOT NULL, segment_id INTEGER NOT NULL, FOREIGN KEY(reservation_id) REFERENCES reservations(reservation_id), FOREIGN KEY(train_id) REFERENCES trains(train_id), FOREIGN KEY(coach_id) REFERENCES coaches(coach_id), FOREIGN KEY(seat_id) REFERENCES seats(seat_id), FOREIGN KEY(route_id, segment_id) REFERENCES segments(route_id, segment_id), UNIQUE(reservation_id, seat_id, segment_id))");
                s.execute("INSERT INTO seat_allocations(allocation_id, reservation_id, train_id, coach_id, seat_id, route_id, segment_id) SELECT allocation_id, reservation_id, train_id, coach_id, seat_id, route_id, segment_id FROM seat_allocations_migration_backup");
                s.execute("DROP TABLE seat_allocations_migration_backup");
                s.execute("CREATE INDEX IF NOT EXISTS idx_allocations_route_segment_seat ON seat_allocations(route_id, segment_id, seat_id)");
                s.execute("CREATE INDEX IF NOT EXISTS idx_reservations_passenger ON reservations(passenger_id)");
                s.execute("CREATE INDEX IF NOT EXISTS idx_reservations_train ON reservations(train_id)");
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally {
                c.setAutoCommit(true);
                s.execute("PRAGMA foreign_keys = ON");
            }
        }
        System.out.println("RailEase database migration completed successfully.");
    }

    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (var ps = c.prepareStatement("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?")) {
            ps.setString(1, table); try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
    private static boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (column.equalsIgnoreCase(rs.getString("name"))) return true;
            return false;
        }
    }
    public static void main(String[] args) {
        try { migrate(); } catch (SQLException e) { System.err.println("RailEase database migration failed; restore the backup if needed."); e.printStackTrace(); }
    }
}
