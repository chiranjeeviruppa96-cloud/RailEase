public class Seat
{
    private int seatID;
    private String seatNumber;

    //CONSTRUCTOR
    public Seat(int seatID, String seatNumber)
    {
        //Validations
        if (seatID <= 0)
            throw new IllegalArgumentException("Invalid seat ID");
        if (seatNumber == null || seatNumber.isBlank())
            throw new IllegalArgumentException("Invalid seat number");

        this.seatID = seatID;
        this.seatNumber = seatNumber;
    }

    //ACCESSOR METHODS
    public int getSeatID()
    {
        return seatID;
    }
    public String getSeatNumber()
    {
        return seatNumber;
    }
}