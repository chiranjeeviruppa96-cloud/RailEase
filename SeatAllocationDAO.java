import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for seat allocations. Segment identity is (route_id, segment_id). */
public class SeatAllocationDAO {
    /** Inserts the allocations belonging to a reservation; normally called by ReservationDAO in its transaction. */
    public boolean addAllocations(Reservation reservation) throws SQLException {
        if (reservation == null) throw new IllegalArgumentException("Reservation cannot be null.");
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                insertAllocations(c, reservation);
                c.commit(); return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    static void insertAllocations(Connection c, Reservation reservation) throws SQLException {
        String sql = "INSERT INTO seat_allocations(reservation_id, train_id, coach_id, seat_id, route_id, segment_id) VALUES(?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (SeatAllocation allocation : reservation.getAllocations()) {
                ps.setInt(1, reservation.getReservationID());
                ps.setInt(2, reservation.getTrain().getTrainID());
                ps.setInt(3, allocation.getCoach().getCoachID());
                ps.setInt(4, allocation.getSeat().getSeatID());
                ps.setInt(5, reservation.getTrain().getRoute().getRouteID());
                ps.setInt(6, allocation.getSegment().getSegmentID());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<SeatAllocation> getAllocationsForReservation(Reservation reservation) throws SQLException {
        if (reservation == null) throw new IllegalArgumentException("Reservation cannot be null.");
        List<SeatAllocation> allocations = new ArrayList<>();
        String sql = "SELECT coach_id, seat_id, route_id, segment_id FROM seat_allocations WHERE reservation_id = ? ORDER BY allocation_id";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservation.getReservationID());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int coachID = rs.getInt("coach_id"), seatID = rs.getInt("seat_id");
                    int routeID = rs.getInt("route_id"), segmentID = rs.getInt("segment_id");
                    if (routeID != reservation.getTrain().getRoute().getRouteID())
                        throw new SQLException("Allocation route does not match the reservation train route.");
                    Coach coach = findCoach(reservation.getTrain(), coachID);
                    Seat seat = coach == null ? null : findSeat(coach, seatID);
                    Segment segment = findSegment(reservation.getTrain(), segmentID);
                    if (coach == null || seat == null || segment == null)
                        throw new SQLException("Could not rebuild a persisted seat allocation; related train data is missing.");
                    SeatAllocation allocation = null;
                    for (SeatAllocation existing : reservation.getAllocations()) {
                        if (existing.getCoach().getCoachID() == coachID
                                && existing.getSeat().getSeatID() == seatID
                                && existing.getSegment().getSegmentID() == segmentID) {
                            allocation = existing;
                            break;
                        }
                    }
                    if (allocation == null) {
                        allocation = new SeatAllocation(coach, seat, segment, reservation);
                        reservation.addAllocation(allocation);
                    }
                    allocations.add(allocation);
                }
            }
        }
        return allocations;
    }

    public List<SeatAllocation> getAllocationsForTrain(int trainID) throws SQLException {
        List<SeatAllocation> result = new ArrayList<>();
        ReservationDAO reservationDAO = new ReservationDAO();
        for (Reservation reservation : reservationDAO.getReservationsForTrain(trainID)) {
            result.addAll(getAllocationsForReservation(reservation));
        }
        return result;
    }

    /** Removes database allocations for a reservation, e.g. during cancellation. */
    public int deleteAllocationsForReservation(int reservationID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM seat_allocations WHERE reservation_id = ?")) {
            ps.setInt(1, reservationID); return ps.executeUpdate();
        }
    }

    /** Rebuilds the in-memory availability manager from persisted CONFIRMED allocations. */
    public void loadAllocationsIntoManager(Train train, List<Reservation> reservations,
                                           SeatAllocationManager manager) throws SQLException {
        if (train == null || reservations == null || manager == null)
            throw new IllegalArgumentException("Train, reservations, and manager are required.");
        if (manager.getTrain().getTrainID() != train.getTrainID())
            throw new IllegalArgumentException("The allocation manager belongs to another train.");

        // Collect first, then swap in one step, so a failure half-way cannot leave the
        // manager with a partial picture of which seats are taken.
        List<SeatAllocation> restored = new ArrayList<>();
        for (Reservation reservation : reservations) {
            if (reservation.getTrain().getTrainID() != train.getTrainID()
                    || reservation.getReservationStatus() != Reservation.ReservationStatus.CONFIRMED) continue;
            for (SeatAllocation allocation : getAllocationsForReservation(reservation)) {
                if (!restored.contains(allocation)) restored.add(allocation);
            }
        }
        manager.restoreAllocations(restored);
    }

    private static Coach findCoach(Train train, int coachID) {
        for (Coach coach : train.getCoaches()) if (coach.getCoachID() == coachID) return coach;
        return null;
    }
    private static Seat findSeat(Coach coach, int seatID) {
        for (Seat seat : coach.getSeats()) if (seat.getSeatID() == seatID) return seat;
        return null;
    }
    private static Segment findSegment(Train train, int segmentID) {
        for (Segment segment : train.getRoute().getSegments()) if (segment.getSegmentID() == segmentID) return segment;
        return null;
    }
}
