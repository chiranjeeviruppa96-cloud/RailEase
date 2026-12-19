import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations for reservations and their allocation records. */
public class ReservationDAO {
    /** Saves a reservation and its seat allocations atomically. Referenced records must already be saved. */
    public boolean addReservation(Reservation reservation) throws SQLException {
        if (reservation == null) throw new IllegalArgumentException("Reservation cannot be null.");
        String sql = "INSERT INTO reservations(reservation_id, passenger_id, train_id, source_station_id, destination_station_id, reservation_status) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, reservation.getReservationID());
                    ps.setInt(2, reservation.getPassenger().getPassengerID());
                    ps.setInt(3, reservation.getTrain().getTrainID());
                    ps.setInt(4, reservation.getSource().getStationID());
                    ps.setInt(5, reservation.getDestination().getStationID());
                    ps.setString(6, reservation.getReservationStatus().name());
                    ps.executeUpdate();
                }
                if (reservation.getReservationStatus() == Reservation.ReservationStatus.CONFIRMED)
                    ensureSeatsStillFree(c, reservation);
                SeatAllocationDAO.insertAllocations(c, reservation);
                c.commit(); return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    /**
     * Last line of defence against double booking. The in-memory SeatAllocationManager is the
     * normal guard, but the database is the source of truth: before a confirmed reservation is
     * stored, make sure none of its (seat, segment) pairs is already held by another CONFIRMED
     * reservation. Cancelled reservations keep their rows for history and are ignored.
     */
    private static void ensureSeatsStillFree(Connection c, Reservation reservation) throws SQLException {
        String sql = "SELECT sa.reservation_id FROM seat_allocations sa "
                + "JOIN reservations r ON r.reservation_id = sa.reservation_id "
                + "WHERE r.reservation_status = 'CONFIRMED' AND sa.reservation_id <> ? "
                + "AND sa.route_id = ? AND sa.segment_id = ? AND sa.seat_id = ? LIMIT 1";
        int routeID = reservation.getTrain().getRoute().getRouteID();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (SeatAllocation allocation : reservation.getAllocations()) {
                ps.setInt(1, reservation.getReservationID());
                ps.setInt(2, routeID);
                ps.setInt(3, allocation.getSegment().getSegmentID());
                ps.setInt(4, allocation.getSeat().getSeatID());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new SQLException("Seat " + allocation.getSeat().getSeatNumber()
                                + " in coach " + allocation.getCoach().getCoachNumber()
                                + " is already booked (reservation " + rs.getInt(1)
                                + ") for part of this journey. Please refresh and try again.");
                    }
                }
            }
        }
    }

    public Reservation getReservationByID(int reservationID) throws SQLException {
        Reservation reservation = readReservationRow(reservationID);
        if (reservation != null) new SeatAllocationDAO().getAllocationsForReservation(reservation);
        return reservation;
    }

    public List<Reservation> getAllReservations() throws SQLException {
        return getReservationsByQuery("SELECT reservation_id FROM reservations ORDER BY reservation_id", null);
    }

    public List<Reservation> getReservationsForPassenger(int passengerID) throws SQLException {
        return getReservationsByQuery("SELECT reservation_id FROM reservations WHERE passenger_id = ? ORDER BY reservation_id", passengerID);
    }

    public List<Reservation> getReservationsForTrain(int trainID) throws SQLException {
        return getReservationsByQuery("SELECT reservation_id FROM reservations WHERE train_id = ? ORDER BY reservation_id", trainID);
    }

    /** Loads train reservations bound to the supplied in-memory train object (needed by the shared availability manager). */
    public List<Reservation> getReservationsForTrain(Train train) throws SQLException {
        if (train == null) throw new IllegalArgumentException("Train cannot be null.");
        List<Reservation> result = getReservationsForTrain(train.getTrainID());
        for (Reservation reservation : result) {
            PersistenceHelper.setField(reservation, "train", train);
            PersistenceHelper.setField(reservation, "allocations", new ArrayList<SeatAllocation>());
            new SeatAllocationDAO().getAllocationsForReservation(reservation);
        }
        return result;
    }

    /** Updates only the status; use cancelReservation to release the stored allocations too. */
    public boolean updateReservationStatus(int reservationID, Reservation.ReservationStatus status) throws SQLException {
        if (status == null) throw new IllegalArgumentException("Reservation status cannot be null.");
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE reservations SET reservation_status = ? WHERE reservation_id = ?")) {
            ps.setString(1, status.name()); ps.setInt(2, reservationID); return ps.executeUpdate() == 1;
        }
    }

    /** Cancels a reservation while retaining its history and releasing its stored seat allocations. */
    public boolean cancelReservation(int reservationID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                String status = null;
                try (PreparedStatement ps = c.prepareStatement("SELECT reservation_status FROM reservations WHERE reservation_id = ?")) {
                    ps.setInt(1, reservationID);
                    try (ResultSet rs = ps.executeQuery()) { if (rs.next()) status = rs.getString(1); }
                }
                if (status == null) { c.rollback(); return false; }
                if (!Reservation.ReservationStatus.CONFIRMED.name().equals(status))
                    throw new SQLException("Only confirmed reservations can be cancelled.");
                // Keep allocation rows for cancelled-ticket history. Availability restoration
                // must load allocations for CONFIRMED reservations only.
                try (PreparedStatement ps = c.prepareStatement("UPDATE reservations SET reservation_status = 'CANCELLED' WHERE reservation_id = ?")) {
                    ps.setInt(1, reservationID); ps.executeUpdate();
                }
                c.commit(); return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    public boolean deleteReservation(int reservationID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM seat_allocations WHERE reservation_id = ?")) {
                    ps.setInt(1, reservationID); ps.executeUpdate();
                }
                int count;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM reservations WHERE reservation_id = ?")) {
                    ps.setInt(1, reservationID); count = ps.executeUpdate();
                }
                c.commit(); return count == 1;
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
            finally { c.setAutoCommit(true); }
        }
    }

    private List<Reservation> getReservationsByQuery(String sql, Integer parameter) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (parameter != null) ps.setInt(1, parameter);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt("reservation_id")); }
        }
        List<Reservation> reservations = new ArrayList<>();
        for (int id : ids) {
            Reservation reservation = readReservationRow(id);
            if (reservation != null) {
                new SeatAllocationDAO().getAllocationsForReservation(reservation);
                reservations.add(reservation);
            }
        }
        return reservations;
    }

    private Reservation readReservationRow(int reservationID) throws SQLException {
        int passengerID, trainID, sourceID, destinationID;
        String status;
        String sql = "SELECT passenger_id, train_id, source_station_id, destination_station_id, reservation_status FROM reservations WHERE reservation_id = ?";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservationID);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                passengerID = rs.getInt("passenger_id"); trainID = rs.getInt("train_id");
                sourceID = rs.getInt("source_station_id"); destinationID = rs.getInt("destination_station_id");
                status = rs.getString("reservation_status");
            }
        }
        Passenger passenger = findPassenger(passengerID);
        Train train = findTrain(trainID);
        if (passenger == null || train == null) throw new SQLException("Reservation references a missing passenger or train.");
        Station source = findRouteStation(train, sourceID), destination = findRouteStation(train, destinationID);
        if (source == null || destination == null) throw new SQLException("Reservation stations are not on the train route.");
        Reservation reservation;
        try {
            // The constructor consumes an auto ID; adoptPersistedID() puts the counter back
            // so reloading reservations does not inflate future reservation IDs.
            int counterBefore = PersistenceHelper.readCounter(Reservation.class, "nextReservationID");
            reservation = new Reservation(passenger, train, source, destination);
            PersistenceHelper.adoptPersistedID(reservation, "reservationID", reservationID,
                    Reservation.class, "nextReservationID", counterBefore);
            reservation.setReservationStatus(Reservation.ReservationStatus.valueOf(status));
        } catch (IllegalArgumentException e) {
            throw new SQLException("Invalid reservation data stored in database (reservation " + reservationID + ").", e);
        }
        return reservation;
    }

    /** Prefer the application-wide Passenger object; fall back to the database. */
    private Passenger findPassenger(int passengerID) throws SQLException {
        for (Passenger cached : RailEaseData.getPassengers()) {
            if (cached.getPassengerID() == passengerID) return cached;
        }
        return new PassengerDAO().getPassengerByID(passengerID);
    }

    /**
     * Prefer the application-wide Train object (its coaches, seats and route are the ones the
     * booking engine uses). Loading a full train from SQLite for every reservation row was
     * wasteful and produced a separate object graph each time.
     */
    private Train findTrain(int trainID) throws SQLException {
        for (Train cached : RailEaseData.getTrains()) {
            if (cached.getTrainID() == trainID) return cached;
        }
        return new TrainDAO().getTrainByID(trainID);
    }

    private Station findRouteStation(Train train, int stationID) {
        for (Station station : train.getRoute().getStations().keySet())
            if (station.getStationID() == stationID) return station;
        return null;
    }
}
