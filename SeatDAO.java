import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for seats. */
public class SeatDAO {
    public boolean addSeat(int coachID, Seat seat) throws SQLException {
        if (seat == null) throw new IllegalArgumentException("Seat cannot be null.");
        String sql = "INSERT INTO seats(seat_id, coach_id, seat_number) VALUES(?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, seat.getSeatID()); ps.setInt(2, coachID); ps.setString(3, seat.getSeatNumber());
            return ps.executeUpdate() == 1;
        }
    }

    public List<Seat> getSeatsForCoach(int coachID) throws SQLException {
        List<Seat> seats = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT seat_id, seat_number FROM seats WHERE coach_id = ? ORDER BY seat_id")) {
            ps.setInt(1, coachID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) seats.add(new Seat(rs.getInt("seat_id"), rs.getString("seat_number")));
            }
        }
        if (!seats.isEmpty()) PersistenceHelper.advanceStaticCounter(Coach.class, "nextSeatID",
                seats.stream().mapToInt(Seat::getSeatID).max().orElse(0) + 1);
        return seats;
    }

    public Seat getSeatByID(int seatID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT seat_id, seat_number FROM seats WHERE seat_id = ?")) {
            ps.setInt(1, seatID);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Seat(rs.getInt("seat_id"), rs.getString("seat_number")) : null;
            }
        }
    }

    public boolean deleteSeat(int seatID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM seats WHERE seat_id = ?")) {
            ps.setInt(1, seatID); return ps.executeUpdate() == 1;
        }
    }

    static void insertSeat(Connection c, int coachID, Seat seat) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO seats(seat_id, coach_id, seat_number) VALUES(?, ?, ?)")) {
            ps.setInt(1, seat.getSeatID()); ps.setInt(2, coachID); ps.setString(3, seat.getSeatNumber()); ps.executeUpdate();
        }
    }
}
