public class SeatAllocation
{
    private final Coach coach;
    private final Seat seat;
    private final Segment segment;
    private final Reservation reservation;

    // CONSTRUCTOR
    public SeatAllocation(Coach coach, Seat seat, Segment segment, Reservation reservation)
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
        boolean seatBelongsToCoach = false;
        for (Seat coachSeat : coach.getSeats())
        {
            if (coachSeat == seat)
            {
                seatBelongsToCoach = true;
                break;
            }
        }
        if (!seatBelongsToCoach)
            throw new IllegalArgumentException("Seat does not belong to the specified coach");
        this.coach = coach;
        this.seat = seat;
        this.segment = segment;
        this.reservation = reservation;
    }

    // DISPLAY METHOD
    @Override
    public String toString()
    {
        return "Coach: " + coach.getCoachNumber() + ", Seat: " + seat.getSeatNumber()
             + ", " + segment + ", Reservation ID: " + reservation.getReservationID();
    }

    // ACCESSOR METHODS
    public Coach getCoach()
    {
        return coach;
    }
    public Seat getSeat()
    {
        return seat;
    }
    public Segment getSegment()
    {
        return segment;
    }
    public Reservation getReservation()
    {
        return reservation;
    }
}