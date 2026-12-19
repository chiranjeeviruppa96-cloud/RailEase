import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for coaches and their seats. */
public class CoachDAO {
    /** Saves one coach and all its seats in a single transaction. */
    public boolean addCoach(int trainID, Coach coach) throws SQLException {
        if (coach == null) throw new IllegalArgumentException("Coach cannot be null.");
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                insertCoach(c, trainID, coach);
                c.commit(); return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    /** Convenience overload when the Train object is already available. */
    public boolean addCoach(Train train, Coach coach) throws SQLException {
        if (train == null) throw new IllegalArgumentException("Train cannot be null.");
        return addCoach(train.getTrainID(), coach);
    }

    public List<Coach> getCoachesForTrain(int trainID) throws SQLException {
        List<Coach> coaches = new ArrayList<>();
        String sql = "SELECT coach_id, coach_number, coach_type FROM coaches WHERE train_id = ? ORDER BY coach_id";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) coaches.add(loadCoach(c, rs.getInt("coach_id"), rs.getString("coach_number"), rs.getString("coach_type")));
            }
        }
        return coaches;
    }

    public Coach getCoachByID(int coachID) throws SQLException {
        String sql = "SELECT coach_id, coach_number, coach_type FROM coaches WHERE coach_id = ?";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, coachID);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? loadCoach(c, rs.getInt("coach_id"), rs.getString("coach_number"), rs.getString("coach_type")) : null;
            }
        }
    }

    public boolean deleteCoach(int coachID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM seats WHERE coach_id = ?")) {
                    ps.setInt(1, coachID); ps.executeUpdate(); // FK restrictions protect seats already used in allocations.
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM coaches WHERE coach_id = ?")) {
                    ps.setInt(1, coachID);
                    int count = ps.executeUpdate();
                    c.commit(); return count == 1;
                }
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    static void insertCoach(Connection c, int trainID, Coach coach) throws SQLException {
        String sql = "INSERT INTO coaches(coach_id, train_id, coach_number, coach_type) VALUES(?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, coach.getCoachID()); ps.setInt(2, trainID);
            ps.setString(3, coach.getCoachNumber()); ps.setString(4, coach.getCoachType().name()); ps.executeUpdate();
        }
        for (Seat seat : coach.getSeats()) SeatDAO.insertSeat(c, coach.getCoachID(), seat);
    }

    private Coach loadCoach(Connection c, int coachID, String coachNumber, String coachType) throws SQLException {
        List<Seat> seats = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT seat_id, seat_number FROM seats WHERE coach_id = ? ORDER BY seat_id")) {
            ps.setInt(1, coachID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) seats.add(new Seat(rs.getInt("seat_id"), rs.getString("seat_number")));
            }
        }
        if (seats.isEmpty()) throw new SQLException("Coach " + coachNumber + " has no persisted seats.");
        // Constructing a Coach consumes seat IDs from Coach.nextSeatID. The real seats
        // are swapped in right afterwards, so put the counter back to avoid inflating it.
        int seatCounterBefore = PersistenceHelper.readCounter(Coach.class, "nextSeatID");
        Coach coach;
        try {
            coach = new Coach(coachID, coachNumber, Coach.CoachType.valueOf(coachType), seats.size());
        } catch (IllegalArgumentException e) {
            throw new SQLException("Invalid coach type stored in database: " + coachType, e);
        }
        PersistenceHelper.setField(coach, "seats", seats);
        PersistenceHelper.settleCounter(Coach.class, "nextSeatID", seatCounterBefore,
                seats.stream().mapToInt(Seat::getSeatID).max().orElse(0) + 1);
        return coach;
    }
}
