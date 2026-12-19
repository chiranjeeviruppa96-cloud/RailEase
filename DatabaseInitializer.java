import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates the RailEase SQLite schema. Existing databases also need DatabaseMigration once. */
public class DatabaseInitializer {
    private DatabaseInitializer() {}

    public static void initializeDatabase() throws SQLException {
        try (Connection c = DatabaseManager.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS stations (station_id INTEGER PRIMARY KEY, station_code TEXT NOT NULL UNIQUE, station_name TEXT NOT NULL, station_type TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS routes (route_id INTEGER PRIMARY KEY, route_name TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS route_stations (route_id INTEGER NOT NULL, station_id INTEGER NOT NULL, station_order INTEGER NOT NULL, cumulative_distance REAL NOT NULL, PRIMARY KEY(route_id, station_order), FOREIGN KEY(route_id) REFERENCES routes(route_id), FOREIGN KEY(station_id) REFERENCES stations(station_id))");
            s.execute("CREATE TABLE IF NOT EXISTS segments (route_id INTEGER NOT NULL, segment_id INTEGER NOT NULL, from_station_id INTEGER NOT NULL, to_station_id INTEGER NOT NULL, distance REAL NOT NULL, PRIMARY KEY(route_id, segment_id), FOREIGN KEY(route_id) REFERENCES routes(route_id), FOREIGN KEY(from_station_id) REFERENCES stations(station_id), FOREIGN KEY(to_station_id) REFERENCES stations(station_id), UNIQUE(route_id, from_station_id, to_station_id))");
            s.execute("CREATE TABLE IF NOT EXISTS trains (train_id INTEGER PRIMARY KEY, train_number TEXT NOT NULL UNIQUE, train_name TEXT NOT NULL, route_id INTEGER NOT NULL, average_speed REAL NOT NULL, departure_time TEXT NOT NULL, FOREIGN KEY(route_id) REFERENCES routes(route_id))");
            s.execute("CREATE TABLE IF NOT EXISTS coaches (coach_id INTEGER PRIMARY KEY, train_id INTEGER NOT NULL, coach_number TEXT NOT NULL, coach_type TEXT NOT NULL, FOREIGN KEY(train_id) REFERENCES trains(train_id), UNIQUE(train_id, coach_number))");
            s.execute("CREATE TABLE IF NOT EXISTS seats (seat_id INTEGER PRIMARY KEY, coach_id INTEGER NOT NULL, seat_number TEXT NOT NULL, FOREIGN KEY(coach_id) REFERENCES coaches(coach_id), UNIQUE(coach_id, seat_number))");
            s.execute("CREATE TABLE IF NOT EXISTS passengers (passenger_id INTEGER PRIMARY KEY, passenger_name TEXT NOT NULL, age INTEGER NOT NULL, gender TEXT NOT NULL, mobile_number TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS reservations (reservation_id INTEGER PRIMARY KEY, passenger_id INTEGER NOT NULL, train_id INTEGER NOT NULL, source_station_id INTEGER NOT NULL, destination_station_id INTEGER NOT NULL, reservation_status TEXT NOT NULL, FOREIGN KEY(passenger_id) REFERENCES passengers(passenger_id), FOREIGN KEY(train_id) REFERENCES trains(train_id), FOREIGN KEY(source_station_id) REFERENCES stations(station_id), FOREIGN KEY(destination_station_id) REFERENCES stations(station_id))");
            s.execute("CREATE TABLE IF NOT EXISTS seat_allocations (allocation_id INTEGER PRIMARY KEY AUTOINCREMENT, reservation_id INTEGER NOT NULL, train_id INTEGER NOT NULL, coach_id INTEGER NOT NULL, seat_id INTEGER NOT NULL, route_id INTEGER NOT NULL, segment_id INTEGER NOT NULL, FOREIGN KEY(reservation_id) REFERENCES reservations(reservation_id), FOREIGN KEY(train_id) REFERENCES trains(train_id), FOREIGN KEY(coach_id) REFERENCES coaches(coach_id), FOREIGN KEY(seat_id) REFERENCES seats(seat_id), FOREIGN KEY(route_id, segment_id) REFERENCES segments(route_id, segment_id), UNIQUE(reservation_id, seat_id, segment_id))");
            s.execute("CREATE INDEX IF NOT EXISTS idx_reservations_passenger ON reservations(passenger_id)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_reservations_train ON reservations(train_id)");
            s.execute("CREATE INDEX IF NOT EXISTS idx_allocations_route_segment_seat ON seat_allocations(route_id, segment_id, seat_id)");
        }
        System.out.println("RailEase database schema initialized.");
    }

    public static void main(String[] args) {
        try {
            initializeDatabase();
            System.out.println("If this database existed before the DAO update, run DatabaseMigration once before using the application.");
        } catch (SQLException e) {
            System.err.println("Database initialization failed."); e.printStackTrace();
        }
    }
}
