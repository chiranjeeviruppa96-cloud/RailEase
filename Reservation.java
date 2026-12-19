import java.util.ArrayList;
import java.util.List;

public class Reservation
{
    private int reservationID;
    private Passenger passenger;
    private Train train;
    private Station source;
    private Station destination;
    private List<SeatAllocation> allocations;

    private ReservationStatus reservationStatus;

    private static int nextReservationID = 5001; // FOR GENERATING RESERVATION ID'S

    // RESERVATION STATUS
    public enum ReservationStatus
    {
        PENDING, CONFIRMED, CANCELLED
    }

    // CONSTRUCTOR
    public Reservation(Passenger passenger, Train train, Station source, Station destination)
    {
        // Validations
        if (passenger == null)
            throw new IllegalArgumentException("Passenger cannot be null");
        if (train == null)
            throw new IllegalArgumentException("Train cannot be null");
        if (source == null)
            throw new IllegalArgumentException("Source station cannot be null");
        if (destination == null)
            throw new IllegalArgumentException("Destination station cannot be null");
        if (source == destination)
            throw new IllegalArgumentException("Source and destination cannot be the same");
        double sourceDistance = train.getRoute().getDistance(source);
        double destinationDistance = train.getRoute().getDistance(destination);
        if (destinationDistance <= sourceDistance)
            throw new IllegalArgumentException("Destination must come after source in the train route");

        this.reservationID = nextReservationID++;
        this.passenger = passenger;
        this.train = train;
        this.source = source;
        this.destination = destination;
        this.allocations = new ArrayList<>();
        this.reservationStatus = ReservationStatus.PENDING;
    }

    // ADD A SEAT ALLOCATION
    void addAllocation(SeatAllocation allocation)
    {
        if (allocation == null)
            throw new IllegalArgumentException("Seat allocation cannot be null");
        if (allocation.getReservation() != this)
            throw new IllegalArgumentException("Allocation belongs to another reservation");
        if (!allocations.contains(allocation))
            allocations.add(allocation);
    }

    // REMOVE A SEAT ALLOCATION
    void removeAllocation(SeatAllocation allocation)
    {
        if (allocation == null)
            throw new IllegalArgumentException("Seat allocation cannot be null");

        allocations.remove(allocation);
    }

    // UPDATE RESERVATION STATUS
    void setReservationStatus(ReservationStatus reservationStatus)
    {
        if (reservationStatus == null)
            throw new IllegalArgumentException("Reservation status cannot be null");

        this.reservationStatus = reservationStatus;
    }

    // DISPLAY RESERVATION DETAILS
    public void displayReservationDetails()
    {
        System.out.println("Reservation ID : " + reservationID);
        System.out.println("Passenger      : " + passenger.getPassengerName());
        System.out.println("Train Number   : " + train.getTrainNumber());
        System.out.println("Source         : " + source.getStationName());
        System.out.println("Destination    : " + destination.getStationName());
        System.out.println("Status         : " + reservationStatus);

        System.out.println("Seat Allocations:");

        if (allocations.isEmpty())
        { 
        System.out.println("No seat allocations yet.");
        return;
        }

        // CREATE A SORTED COPY OF THE ALLOCATIONS
        List<SeatAllocation> sortedAllocations = new ArrayList<>(allocations);

        sortedAllocations.sort((a, b) -> Double.compare(
            train.getRoute().getDistance(a.getSegment().getFromStation()),
            train.getRoute().getDistance(b.getSegment().getFromStation())));
            
        // INITIALIZE THE FIRST JOURNEY PORTION
        SeatAllocation firstAllocation = sortedAllocations.get(0);
        Coach currentCoach = firstAllocation.getCoach();
        Seat currentSeat = firstAllocation.getSeat();
        Station portionStart = firstAllocation.getSegment().getFromStation();
        Station portionEnd = firstAllocation.getSegment().getToStation();
        // PROCESS THE REMAINING ALLOCATIONS
        for (int i = 1; i < sortedAllocations.size(); i++)
        {
            SeatAllocation allocation = sortedAllocations.get(i);
            boolean sameSeat = allocation.getCoach() == currentCoach && allocation.getSeat() == currentSeat;
            boolean consecutiveSegment =
            allocation.getSegment().getFromStation() == portionEnd;
            if (sameSeat && consecutiveSegment)
            {
                // EXTEND THE CURRENT JOURNEY PORTION
                portionEnd = allocation.getSegment().getToStation();
            }
            else
            {
                // DISPLAY THE COMPLETED PORTION
                displaySeatPortion(currentCoach,currentSeat,portionStart,portionEnd);
                // START A NEW PORTION
                currentCoach = allocation.getCoach();
                currentSeat = allocation.getSeat();
                portionStart = allocation.getSegment().getFromStation();
                portionEnd = allocation.getSegment().getToStation();
            }
        }
        // DISPLAY THE LAST PORTION
        displaySeatPortion(currentCoach,currentSeat,portionStart,portionEnd);
    }

    // DISPLAY ONE CONTINUOUS JOURNEY PORTION
    private void displaySeatPortion(Coach coach,Seat seat,Station from,Station to)
    {
        System.out.println("Coach: " + coach.getCoachNumber()+ ", Seat: " + seat.getSeatNumber()+ 
        ", Journey: " + from.getStationName()+ " -> " + to.getStationName());
    }

    // ACCESSOR METHODS
    public int getReservationID()
    {
        return reservationID;
    }
    public Passenger getPassenger()
    {
        return passenger;
    }
    public Train getTrain()
    {
        return train;
    }
    public Station getSource()
    {
        return source;
    }
    public Station getDestination()
    {
        return destination;
    }
    public List<SeatAllocation> getAllocations()
    {
        return new ArrayList<>(allocations);
    }
    public ReservationStatus getReservationStatus()
    {
        return reservationStatus;
    }
    public int getAllocationCount()
    {
        return allocations.size();
    }
}