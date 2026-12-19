import java.util.ArrayList;
import java.util.List;

public class ReservationManager
{
    private final SeatAllocationManager allocationManager;
    private final List<Reservation> reservations;

    // REPRESENTS ONE PORTION OF A PLANNED JOURNEY
    private static class PlannedPortion
    {
        private final Coach coach;
        private final Seat seat;
        private final List<Segment> segments;

        public PlannedPortion(
                Coach coach, Seat seat, List<Segment> segments)
        {
            this.coach = coach;
            this.seat = seat;
            this.segments = new ArrayList<>(segments);
        }
    }


    // CONSTRUCTOR
    public ReservationManager(SeatAllocationManager allocationManager)
    {
        if (allocationManager == null)
            throw new IllegalArgumentException(
                "Seat Allocation Manager cannot be null");

        this.allocationManager = allocationManager;
        this.reservations = new ArrayList<>();
    }


    // =========================================================
    // GET THE SEGMENTS BETWEEN SOURCE AND DESTINATION
    // =========================================================

    private List<Segment> getJourneySegments(
            Station source, Station destination)
    {
        if (source == null)
            throw new IllegalArgumentException(
                "Source station cannot be null");

        if (destination == null)
            throw new IllegalArgumentException(
                "Destination station cannot be null");

        if (source == destination)
            throw new IllegalArgumentException(
                "Source and destination cannot be the same");

        Train train = allocationManager.getTrain();

        // VALIDATE STATION ORDER
        double sourceDistance =
            train.getRoute().getDistance(source);

        double destinationDistance =
            train.getRoute().getDistance(destination);

        if (destinationDistance <= sourceDistance)
            throw new IllegalArgumentException(
                "Destination must come after source in the train route");

        List<Segment> routeSegments =
            train.getRoute().getSegments();

        List<Segment> journeySegments = new ArrayList<>();

        boolean journeyStarted = false;

        for (Segment segment : routeSegments)
        {
            if (!journeyStarted)
            {
                if (segment.getFromStation() == source)
                    journeyStarted = true;
                else
                    continue;
            }

            journeySegments.add(segment);

            if (segment.getToStation() == destination)
                break;
        }

        // VALIDATE THAT THE COMPLETE JOURNEY WAS FOUND
        if (journeySegments.isEmpty()
                || journeySegments.get(
                    journeySegments.size() - 1
                ).getToStation() != destination)
        {
            throw new IllegalArgumentException(
                "Source or destination is not part of the train route");
        }

        return journeySegments;
    }


    // =========================================================
    // REGISTER A CONFIRMED RESERVATION
    // =========================================================

    private synchronized void registerReservation(
            Reservation reservation)
    {
        if (reservation == null)
            throw new IllegalArgumentException(
                "Reservation cannot be null");

        if (reservation.getReservationStatus()
                != Reservation.ReservationStatus.CONFIRMED)
        {
            throw new IllegalStateException(
                "Only confirmed reservations can be registered");
        }

        for (Reservation existing : reservations)
        {
            if (existing.getReservationID()
                    == reservation.getReservationID())
            {
                throw new IllegalArgumentException(
                    "Reservation is already registered");
            }
        }

        reservations.add(reservation);
    }


    // =========================================================
    // FIND A COMPLETE ARRANGEMENT USING LONGEST-FIRST BACKTRACKING
    // =========================================================

    // EXISTING METHOD: SEARCH ALL COACH TYPES
    private List<PlannedPortion> findArrangement(
            Train train,
            List<Segment> journeySegments,
            int currentIndex)
    {
        return findArrangement(
            train, journeySegments, currentIndex, null);
    }


    // FIND A COMPLETE ARRANGEMENT USING LONGEST-FIRST BACKTRACKING
    // A null coachType means all coach types are allowed.
    private List<PlannedPortion> findArrangement(
            Train train,
            List<Segment> journeySegments,
            int currentIndex,
            Coach.CoachType coachType)
    {
        // BASE CASE: COMPLETE JOURNEY ARRANGED
        if (currentIndex == journeySegments.size())
            return new ArrayList<>();

        // TRY THE LONGEST PORTION FIRST
        for (int endIndex = journeySegments.size();
                endIndex > currentIndex;
                endIndex--)
        {
            List<Segment> portionSegments = new ArrayList<>(
                journeySegments.subList(currentIndex, endIndex));

            // TRY EACH COACH
            for (Coach coach : train.getCoaches())
            {
                // WHEN SELECTED, USE ONLY THE REQUESTED COACH TYPE
                if (coachType != null
                        && coach.getCoachType() != coachType)
                {
                    continue;
                }

                // TRY EACH SEAT IN THIS COACH
                for (Seat seat : coach.getSeats())
                {
                    boolean available = true;

                    // CHECK THE SEAT THROUGHOUT THIS PORTION
                    for (Segment segment : portionSegments)
                    {
                        if (!allocationManager.isSeatAvailable(
                                seat, segment))
                        {
                            available = false;
                            break;
                        }
                    }

                    if (!available)
                        continue;

                    // TEMPORARILY SELECT THIS PORTION
                    PlannedPortion selectedPortion =
                        new PlannedPortion(
                            coach, seat, portionSegments);

                    // ARRANGE THE REMAINING JOURNEY
                    List<PlannedPortion> remainingArrangement =
                        findArrangement(
                            train,
                            journeySegments,
                            endIndex,
                            coachType);

                    // IF THE REMAINING JOURNEY CAN BE COMPLETED
                    if (remainingArrangement != null)
                    {
                        List<PlannedPortion> completeArrangement =
                            new ArrayList<>();

                        completeArrangement.add(selectedPortion);
                        completeArrangement.addAll(remainingArrangement);

                        return completeArrangement;
                    }

                    // OTHERWISE, BACKTRACK AND TRY ANOTHER SEAT
                }
            }
        }

        // NO COMPLETE ARRANGEMENT EXISTS FROM THIS POSITION
        return null;
    }

    // =========================================================
    // DIRECT BOOKING
    // =========================================================

    public Reservation bookDirectReservation(
            Passenger passenger,
            Station source,
            Station destination)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        // SYNCHRONIZE AVAILABILITY CHECK AND ALLOCATION
        synchronized (allocationManager)
        {
            Train train = allocationManager.getTrain();

            List<Segment> journeySegments =
                getJourneySegments(source, destination);

            // SEARCH FOR ONE SEAT AVAILABLE THROUGHOUT THE JOURNEY
            for (Coach coach : train.getCoaches())
            {
                for (Seat seat : coach.getSeats())
                {
                    boolean availableForEntireJourney = true;

                    for (Segment segment : journeySegments)
                    {
                        if (!allocationManager.isSeatAvailable(
                                seat, segment))
                        {
                            availableForEntireJourney = false;
                            break;
                        }
                    }

                    if (!availableForEntireJourney)
                        continue;

                    // CREATE A RESERVATION AFTER FINDING A SUITABLE SEAT
                    Reservation reservation = new Reservation(
                        passenger, train, source, destination);

                    try
                    {
                        // ALLOCATE THE SAME SEAT FOR EVERY SEGMENT
                        for (Segment segment : journeySegments)
                        {
                            allocationManager.allocateSeat(
                                coach, seat, segment, reservation);
                        }

                        // CONFIRM ONLY AFTER ALL ALLOCATIONS SUCCEED
                        reservation.setReservationStatus(
                            Reservation.ReservationStatus.CONFIRMED);

                        // STORE THE CONFIRMED RESERVATION
                        registerReservation(reservation);

                        return reservation;
                    }
                    catch (RuntimeException e)
                    {
                        // ROLLBACK ALLOCATIONS IF BOOKING FAILS
                        allocationManager.releaseAllocations(reservation);
                        throw e;
                    }
                }
            }

            // NO SINGLE SEAT COVERS THE COMPLETE JOURNEY
            return null;
        }
    }


    // DIRECT BOOKING FOR A SPECIFIC COACH TYPE
    public Reservation bookDirectReservation(
            Passenger passenger,
            Station source,
            Station destination,
            Coach.CoachType coachType)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        if (coachType == null)
            throw new IllegalArgumentException(
                "Coach type cannot be null");

        synchronized (allocationManager)
        {
            Train train = allocationManager.getTrain();

            List<Segment> journeySegments =
                getJourneySegments(source, destination);

            // SEARCH ONLY COACHES OF THE SELECTED TYPE
            for (Coach coach : train.getCoaches())
            {
                if (coach.getCoachType() != coachType)
                    continue;

                for (Seat seat : coach.getSeats())
                {
                    boolean availableForEntireJourney = true;

                    // THE SAME SEAT MUST BE FREE ON EVERY SEGMENT
                    for (Segment segment : journeySegments)
                    {
                        if (!allocationManager.isSeatAvailable(
                                seat, segment))
                        {
                            availableForEntireJourney = false;
                            break;
                        }
                    }

                    if (!availableForEntireJourney)
                        continue;

                    Reservation reservation = new Reservation(
                        passenger, train, source, destination);

                    try
                    {
                        // ALLOCATE THE SAME SEAT FOR THE FULL JOURNEY
                        for (Segment segment : journeySegments)
                        {
                            allocationManager.allocateSeat(
                                coach, seat, segment, reservation);
                        }

                        reservation.setReservationStatus(
                            Reservation.ReservationStatus.CONFIRMED);

                        registerReservation(reservation);
                        return reservation;
                    }
                    catch (RuntimeException e)
                    {
                        allocationManager.releaseAllocations(reservation);
                        throw e;
                    }
                }
            }

            // NO DIRECT SEAT IS AVAILABLE IN THIS COACH TYPE
            return null;
        }
    }


    // =========================================================
    // SEGMENT-BASED BOOKING
    // =========================================================

    public Reservation bookSegmentBasedReservation(
            Passenger passenger,
            Station source,
            Station destination)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        synchronized (allocationManager)
        {
            Train train = allocationManager.getTrain();

            List<Segment> journeySegments =
                getJourneySegments(source, destination);

            // SEARCH FOR A COMPLETE ARRANGEMENT
            List<PlannedPortion> arrangement =
                findArrangement(train, journeySegments, 0);

            // NO COMPLETE ARRANGEMENT EXISTS
            if (arrangement == null)
            {
                System.out.println(
                    "No complete segment-based arrangement is available.");

                return null;
            }

            // CREATE ONE RESERVATION FOR THE ENTIRE JOURNEY
            Reservation reservation = new Reservation(
                passenger, train, source, destination);

            try
            {
                // ALLOCATE THE SELECTED SEATS
                for (PlannedPortion portion : arrangement)
                {
                    for (Segment segment : portion.segments)
                    {
                        allocationManager.allocateSeat(
                            portion.coach,
                            portion.seat,
                            segment,
                            reservation);
                    }
                }

                // CONFIRM AFTER ALL ALLOCATIONS SUCCEED
                reservation.setReservationStatus(
                    Reservation.ReservationStatus.CONFIRMED);

                // STORE THE CONFIRMED RESERVATION
                registerReservation(reservation);

                return reservation;
            }
            catch (RuntimeException e)
            {
                // REMOVE EVERY ALLOCATION MADE FOR THIS RESERVATION
                allocationManager.releaseAllocations(reservation);
                throw e;
            }
        }
    }


    // SEGMENT-BASED BOOKING FOR A SPECIFIC COACH TYPE
    public Reservation bookSegmentBasedReservation(
            Passenger passenger,
            Station source,
            Station destination,
            Coach.CoachType coachType)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        if (coachType == null)
            throw new IllegalArgumentException(
                "Coach type cannot be null");

        synchronized (allocationManager)
        {
            Train train = allocationManager.getTrain();

            List<Segment> journeySegments =
                getJourneySegments(source, destination);

            // FIND A LONGEST-FIRST ARRANGEMENT IN THIS COACH TYPE ONLY
            List<PlannedPortion> arrangement =
                findArrangement(
                    train, journeySegments, 0, coachType);

            if (arrangement == null)
            {
                System.out.println(
                    "No complete segment-based arrangement is available "
                    + "for coach type " + coachType + ".");

                return null;
            }

            // ONE RESERVATION COVERS THE COMPLETE JOURNEY
            Reservation reservation = new Reservation(
                passenger, train, source, destination);

            try
            {
                for (PlannedPortion portion : arrangement)
                {
                    for (Segment segment : portion.segments)
                    {
                        allocationManager.allocateSeat(
                            portion.coach,
                            portion.seat,
                            segment,
                            reservation);
                    }
                }

                reservation.setReservationStatus(
                    Reservation.ReservationStatus.CONFIRMED);

                registerReservation(reservation);
                return reservation;
            }
            catch (RuntimeException e)
            {
                // ROLLBACK EVERY ALLOCATION IF ANY STEP FAILS
                allocationManager.releaseAllocations(reservation);
                throw e;
            }
        }
    }


    // =========================================================
    // MAIN BOOKING WORKFLOW
    // =========================================================

    public Reservation bookReservation(
            Passenger passenger,
            Station source,
            Station destination,
            boolean trySegmentBooking)
    {
        // FIRST, ATTEMPT DIRECT BOOKING
        System.out.println("Checking direct booking availability...");

        Reservation reservation =
            bookDirectReservation(passenger, source, destination);

        // DIRECT BOOKING SUCCEEDED
        if (reservation != null)
        {
            System.out.println("Direct booking successful!");

            reservation.displayReservationDetails();

            return reservation;
        }

        // DIRECT BOOKING FAILED
        System.out.println(
            "No single seat is available for the complete journey.");

        // PASSENGER'S DECISION
        if (!trySegmentBooking)
        {
            System.out.println(
                "Segment-based booking declined.");

            System.out.println(
                "No reservation has been created.");

            return null;
        }

        // PASSENGER AGREED TO SEGMENT-BASED BOOKING
        System.out.println(
            "Attempting segment-based booking...");

        reservation = bookSegmentBasedReservation(
            passenger, source, destination);

        if (reservation != null)
        {
            System.out.println(
                "Segment-based booking successful!");

            reservation.displayReservationDetails();
        }
        else
        {
            System.out.println(
                "The complete journey could not be arranged.");
        }

        return reservation;
    }


    // MAIN BOOKING WORKFLOW FOR A SPECIFIC COACH TYPE
    // trySegmentBooking should be true only after the passenger agrees.
    public Reservation bookReservation(
            Passenger passenger,
            Station source,
            Station destination,
            Coach.CoachType coachType,
            boolean trySegmentBooking)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        if (coachType == null)
            throw new IllegalArgumentException(
                "Coach type cannot be null");

        System.out.println(
            "Checking direct availability for " + coachType + "...");

        Reservation reservation = bookDirectReservation(
            passenger, source, destination, coachType);

        if (reservation != null)
        {
            System.out.println("Direct booking successful!");
            reservation.displayReservationDetails();
            return reservation;
        }

        System.out.println(
            "No single seat of type " + coachType
            + " is available for the complete journey.");

        if (!trySegmentBooking)
        {
            System.out.println(
                "Segment-based booking declined. No reservation created.");
            return null;
        }

        System.out.println(
            "Attempting segment-based booking using " + coachType + "...");

        reservation = bookSegmentBasedReservation(
            passenger, source, destination, coachType);

        if (reservation != null)
        {
            System.out.println("Segment-based booking successful!");
            reservation.displayReservationDetails();
        }
        else
        {
            System.out.println(
                "The complete journey could not be arranged in coach type "
                + coachType + ".");
        }

        return reservation;
    }


    // =========================================================
    // FIND RESERVATION BY ID
    // =========================================================

    public synchronized Reservation findReservation(
            int reservationID)
    {
        if (reservationID <= 0)
            throw new IllegalArgumentException(
                "Reservation ID must be positive");

        for (Reservation reservation : reservations)
        {
            if (reservation.getReservationID() == reservationID)
                return reservation;
        }

        return null;
    }


    // =========================================================
    // GET ALL RESERVATIONS OF A PASSENGER
    // =========================================================

    public synchronized List<Reservation> getPassengerReservations(
            Passenger passenger)
    {
        if (passenger == null)
            throw new IllegalArgumentException(
                "Passenger cannot be null");

        List<Reservation> passengerReservations = new ArrayList<>();

        for (Reservation reservation : reservations)
        {
            if (reservation.getPassenger().getPassengerID() == passenger.getPassengerID())
                passengerReservations.add(reservation);
        }

        return passengerReservations;
    }


    // =========================================================
    // GET ALL RESERVATIONS
    // =========================================================

    public synchronized List<Reservation> getAllReservations()
    {
        return new ArrayList<>(reservations);
    }

    /** Adds a reservation reconstructed from SQLite. Confirmed allocations must already be restored into the manager. */
    public synchronized void restorePersistedReservation(Reservation reservation)
    {
        if (reservation == null) throw new IllegalArgumentException("Reservation cannot be null");
        if (reservation.getTrain().getTrainID() != allocationManager.getTrain().getTrainID())
            throw new IllegalArgumentException("Reservation belongs to another train");
        for (Reservation existing : reservations)
            if (existing.getReservationID() == reservation.getReservationID()) return;
        reservations.add(reservation);
    }


    // =========================================================
    // DISPLAY ALL RESERVATIONS
    // =========================================================

    public void displayAllReservations()
    {
        List<Reservation> allReservations = getAllReservations();

        if (allReservations.isEmpty())
        {
            System.out.println("No reservations found.");
            return;
        }

        System.out.println("\n========== ALL RESERVATIONS ==========");

        for (Reservation reservation : allReservations)
        {
            reservation.displayReservationDetails();

            System.out.println(
                "--------------------------------------");
        }
    }


    // =========================================================
    // CANCEL A CONFIRMED RESERVATION
    // =========================================================

    public void cancelReservation(Reservation reservation)
    {
        if (reservation == null)
            throw new IllegalArgumentException(
                "Reservation cannot be null");

        synchronized (allocationManager)
        {
            // ENSURE THIS MANAGER OWNS THE RESERVATION
            Reservation registeredReservation =
                findReservation(reservation.getReservationID());

            if (registeredReservation != reservation)
            {
                throw new IllegalArgumentException(
                    "Reservation is not managed by this ReservationManager");
            }

            if (reservation.getTrain() != allocationManager.getTrain())
            {
                throw new IllegalArgumentException(
                    "Reservation belongs to another train");
            }

            if (reservation.getReservationStatus()
                    != Reservation.ReservationStatus.CONFIRMED)
            {
                throw new IllegalStateException(
                    "Only confirmed reservations can be cancelled");
            }

            // RELEASE ALL SEAT ALLOCATIONS
            allocationManager.releaseAllocations(reservation);

            // RETAIN THE RESERVATION RECORD
            reservation.setReservationStatus(
                Reservation.ReservationStatus.CANCELLED);

            System.out.println(
                "Reservation " + reservation.getReservationID()
                + " cancelled successfully.");
        }
    }


    // =========================================================
    // DISCARD A BOOKING THAT COULD NOT BE SAVED
    // =========================================================

    // Rolls back a reservation that exists only in memory (for example when
    // the database write failed). Unlike cancelReservation(), nothing is kept:
    // the seats are released AND the reservation is removed from this manager,
    // so no phantom "cancelled" record appears for a booking that was never saved.
    public void discardReservation(Reservation reservation)
    {
        if (reservation == null)
            throw new IllegalArgumentException(
                "Reservation cannot be null");

        synchronized (allocationManager)
        {
            allocationManager.releaseAllocations(reservation);

            synchronized (this)
            {
                reservations.remove(reservation);
            }

            reservation.setReservationStatus(
                Reservation.ReservationStatus.CANCELLED);
        }
    }


    // =========================================================
    // GET ALLOCATION MANAGER
    // =========================================================

    public SeatAllocationManager getAllocationManager()
    {
        return allocationManager;
    }

    // =========================================================
// COUNT DIRECTLY AVAILABLE SEATS FOR A COACH TYPE
// =========================================================

public synchronized int getDirectAvailabilityCount(
        Station source,
        Station destination,
        Coach.CoachType coachType)
{
    if (coachType == null)
        throw new IllegalArgumentException(
            "Coach type cannot be null");

    // Get all segments between source and destination.
    List<Segment> journeySegments =
        getJourneySegments(source, destination);

    Train train = allocationManager.getTrain();

    int availableCount = 0;

    // Check every coach of the selected type.
    for (Coach coach : train.getCoaches())
    {
        if (coach.getCoachType() != coachType)
            continue;

        // Check every seat in this coach.
        for (Seat seat : coach.getSeats())
        {
            boolean availableForEntireJourney = true;

            // The seat must be free on EVERY journey segment.
            for (Segment segment : journeySegments)
            {
                if (!allocationManager.isSeatAvailable(seat, segment))
                {
                    availableForEntireJourney = false;
                    break;
                }
            }

            if (availableForEntireJourney)
                availableCount++;
        }
    }

    return availableCount;
}
}