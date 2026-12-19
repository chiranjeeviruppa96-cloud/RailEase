import java.util.*;

public class Coach
{
    private int coachID;
    private String coachNumber;
    private CoachType coachType;
    private List<Seat> seats;
    
    private static int nextSeatID = 1;

    //COACH TYPES
    public enum CoachType
    {
        SLEEPER,AC_3_TIER,AC_2_TIER,AC_1_TIER,CHAIR_CAR,GENERAL
    }

    //CONSTRUCTOR
    public Coach(int coachID, String coachNumber, CoachType coachType, int seatCount)
    {
        //Validations
        if (coachID <= 0)
            throw new IllegalArgumentException("Invalid coach ID");
        if (coachNumber == null || coachNumber.isBlank())
            throw new IllegalArgumentException("Invalid coach number");
        if (coachType == null)
            throw new IllegalArgumentException("Coach type cannot be null");
        if (seatCount <= 0)
            throw new IllegalArgumentException("Seat count must be positive");

        this.coachID = coachID;
        this.coachNumber = coachNumber;
        this.coachType = coachType;
        this.seats = new ArrayList<>();

        for (int i = 1; i <= seatCount; i++)
        {
            Seat seat = new Seat(nextSeatID++,String.valueOf(i));
            seats.add(seat);
        }
    }

    //ACCESSOR METHODS
    public int getCoachID()
    {
        return coachID;
    }
    public String getCoachNumber()
    {
        return coachNumber;
    }
    public CoachType getCoachType()
    {
        return coachType;
    }
    public List<Seat> getSeats()
    {
        return new ArrayList<>(seats);
    }
    public int getSeatCount()
    {
        return seats.size();
    }
    public Seat getSeat(String seatNumber)
    {
        for (Seat seat : seats)
        {
            if (seat.getSeatNumber().equals(seatNumber))
                return seat;
        }
        return null;
    }
}