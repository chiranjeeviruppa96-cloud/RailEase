import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for passengers. Requires age and gender columns in passengers. */
public class PassengerDAO {
    public boolean addPassenger(Passenger passenger) throws SQLException {
        if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null.");
        String sql = "INSERT INTO passengers(passenger_id, passenger_name, age, gender, mobile_number) VALUES(?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, passenger.getPassengerID()); ps.setString(2, passenger.getPassengerName());
            ps.setInt(3, passenger.getAge()); ps.setString(4, passenger.getGender().name());
            ps.setString(5, passenger.getMobileNumber()); return ps.executeUpdate() == 1;
        }
    }

    public Passenger getPassengerByID(int passengerID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT passenger_id, passenger_name, age, gender, mobile_number FROM passengers WHERE passenger_id = ?")) {
            ps.setInt(1, passengerID);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapPassenger(rs) : null; }
        }
    }

    public List<Passenger> getAllPassengers() throws SQLException {
        List<Passenger> passengers = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT passenger_id, passenger_name, age, gender, mobile_number FROM passengers ORDER BY passenger_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) passengers.add(mapPassenger(rs));
        }
        return passengers;
    }

    public boolean updatePassenger(Passenger passenger) throws SQLException {
        if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null.");
        String sql = "UPDATE passengers SET passenger_name = ?, age = ?, gender = ?, mobile_number = ? WHERE passenger_id = ?";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, passenger.getPassengerName()); ps.setInt(2, passenger.getAge());
            ps.setString(3, passenger.getGender().name()); ps.setString(4, passenger.getMobileNumber());
            ps.setInt(5, passenger.getPassengerID()); return ps.executeUpdate() == 1;
        }
    }

    public boolean deletePassenger(int passengerID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM passengers WHERE passenger_id = ?")) {
            ps.setInt(1, passengerID); return ps.executeUpdate() == 1;
        }
    }

    private Passenger mapPassenger(ResultSet rs) throws SQLException {
        int storedID = rs.getInt("passenger_id");
        try {
            // The constructor consumes an auto ID; adoptPersistedID() puts the counter
            // back so that reloading passengers does not inflate future IDs.
            int counterBefore = PersistenceHelper.readCounter(Passenger.class, "nextPassengerID");
            Passenger passenger = new Passenger(rs.getString("passenger_name"), rs.getInt("age"),
                    Passenger.Gender.valueOf(rs.getString("gender")), rs.getString("mobile_number"));
            PersistenceHelper.adoptPersistedID(passenger, "passengerID", storedID,
                    Passenger.class, "nextPassengerID", counterBefore);
            return passenger;
        } catch (IllegalArgumentException e) {
            throw new SQLException("Invalid passenger data stored in the database (passenger ID "
                    + storedID + "): " + e.getMessage(), e);
        }
    }
}
