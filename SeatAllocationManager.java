import java.util.ArrayList;
import java.util.List;

public class SeatAllocationManager
{
    private final Train train;
    private final List<SeatAllocation> allocations;

    // CONSTRUCTOR
    public SeatAllocationManager(Train train)
    {
        if (train == null)
            throw new IllegalArgumentException("Train cannot be null");
        this.train = train;
        this.allocations = new ArrayList<>();
    }

    // CHECK WHETHER A COACH BELONGS TO THIS TRAIN
    private boolean containsCoach(Coach coach)
    {
        if (coach == null)
            return false;
        for (Coach existingCoach : train.getCoaches())
        {
            if (existingCoach == coach)
                return true;
        }
        return false;
    }

    // CHECK WHETHER A SEGMENT BELONGS TO THIS TRAIN'S ROUTE
    private boolean containsSegment(Segment segment)
    {
        if (segment == null)
            return false;
        for (Segment existingSegment : train.getRoute().getSegments())
        {
            if (existingSegment == segment)
                return true;
        }
        return false;
    }

    // CHECK WHETHER A SEAT BELONGS TO THIS TRAIN
    private boolean containsSeat(Seat seat)
    {
        if (seat == null)
            return false;
        for (Coach coach : train.getCoaches())
        {
            for (Seat existingSeat : coach.getSeats())
            {
                if (existingSeat == seat)
                    return true;
            }
        }
        return false;
    }

    // CHECK WHETHER A SEAT BELONGS TO A SPECIFIC COACH
    private boolean containsSeat(Coach coach, Seat seat)
    {
        if (coach == null || seat == null)
            return false;
        for (Seat existingSeat : coach.getSeats())
        {
            if (existingSeat == seat)
                return true;
        }
        return false;
    }

    // CHECK WHETHER A SEGMENT FALLS WITHIN A RESERVATION'S JOURNEY
    private boolean isSegmentWithinJourney(Segment segment, Reservation reservation)
    {
        double sourceDistance = train.getRoute().getDistance(reservation.getSource());
        double destinationDistance = train.getRoute().getDistance(reservation.getDestination());
        double segmentStartDistance = train.getRoute().getDistance(segment.getFromStation());
        double segmentEndDistance = train.getRoute().getDistance(segment.getToStation());

        return segmentStartDistance >= sourceDistance && segmentEndDistance <= destinationDistance;
    }

    // CHECK WHETHER A SEAT IS AVAILABLE FOR A SEGMENT
    public synchronized boolean isSeatAvailable(Seat seat, Segment segment)
    {
        if (seat == null)
            throw new IllegalArgumentException("Seat cannot be null");
        if (segment == null)
            throw new IllegalArgumentException("Segment cannot be null");
        if (!containsSeat(seat))
            throw new IllegalArgumentException("Seat does not belong to this train");
        if (!containsSegment(segment))
            throw new IllegalArgumentException("Segment does not belong to this train's route");

        for (SeatAllocation allocation : allocations)
        {
            if (allocation.getSeat() == seat
                    && allocation.getSegment() == segment)
            {
                return false;
            }
        }
        return true;
    }

    // FIND AVAILABLE SEATS FOR A SEGMENT
    public List<Seat> findAvailableSeats(Segment segment)
    {
        if (segment == null)
            throw new IllegalArgumentException("Segment cannot be null");
        if (!containsSegment(segment))
            throw new IllegalArgumentException("Segment does not belong to this train's route");

        List<Seat> availableSeats = new ArrayList<>();
        for (Coach coach : train.getCoaches())
        {
            for (Seat seat : coach.getSeats())
            {
                if (isSeatAvailable(seat, segment))
                    availableSeats.add(seat);
            }
        }
        return availableSeats;
    }

    // ALLOCATE A SEAT FOR ONE SEGMENT
    public synchronized void allocateSeat(Coach coach,Seat seat,Segment segment,Reservation reservation)
    {
        // Validations
        if (coach == null)
            throw new IllegalArgumentException("Coach cannot be null");
        if (seat == null)
            throw new IllegalArgumentException("Seat cannot be null");
        if (segment == null)
            throw new IllegalArgumentException("Segment cannot be null");
        if (reservation == null)
            throw new IllegalArgumentException("Reservation cannot be null");
        if (reservation.getTrain() != train)
            throw new IllegalArgumentException("Reservation belongs to another train");
        if (reservation.getReservationStatus()!= Reservation.ReservationStatus.PENDING)
        {
            throw new IllegalStateException("Only pending reservations can receive allocations");
        }
        if (!containsCoach(coach))
            throw new IllegalArgumentException("Coach does not belong to this train");
        if (!containsSeat(coach, seat))
            throw new IllegalArgumentException("Seat does not belong to the specified coach");
        if (!containsSegment(segment))
            throw new IllegalArgumentException("Segment does not belong to this train's route");
        if (!isSegmentWithinJourney(segment, reservation))
            throw new IllegalArgumentException("Segment is outside the reservation journey");
        if (!isSeatAvailable(seat, segment))
            throw new IllegalStateException("Seat is already allocated for this segment");

        // Create Allocation
        SeatAllocation allocation = new SeatAllocation(coach, seat, segment, reservation);

        // Update both Allocation lists
        allocations.add(allocation);
        reservation.addAllocation(allocation);
    }

    // RELEASE ALLOCATIONS BELONGING TO A RESERVATION
    public synchronized void releaseAllocations(Reservation reservation)
    {
        if (reservation == null)
            throw new IllegalArgumentException("Reservation cannot be null");
        if (reservation.getTrain() != train)
            throw new IllegalArgumentException("Reservation belongs to another train");

        List<SeatAllocation> reservationAllocations = new ArrayList<>(allocations);
        for (SeatAllocation allocation : reservationAllocations)
        {
            if (allocation.getReservation() == reservation)
            {
                allocations.remove(allocation);
                reservation.removeAllocation(allocation);
            }
        }
    }

    // REPLACE THE IN-MEMORY ALLOCATIONS WITH ONES RESTORED FROM THE DATABASE
    // (package-private: used by SeatAllocationDAO instead of reflection)
    synchronized void restoreAllocations(List<SeatAllocation> restored)
    {
        if (restored == null)
            throw new IllegalArgumentException("Restored allocations cannot be null");

        allocations.clear();
        for (SeatAllocation allocation : restored)
        {
            if (allocation != null && !allocations.contains(allocation))
                allocations.add(allocation);
        }
    }

    // GET A COPY OF ALL ALLOCATIONS
    public List<SeatAllocation> getAllocations()
    {
        return new ArrayList<>(allocations);
    }

    // GET THE MANAGED TRAIN
    public Train getTrain()
    {
        return train;
    }
}