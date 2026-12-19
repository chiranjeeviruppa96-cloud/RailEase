public class Passenger
{
    // GENDER TYPES
    public enum Gender
    {
        MALE,FEMALE    
    }

    private static final int MAX_AGE = 120;
    private static final int MOBILE_DIGITS = 10;

    // NOT FINAL: PersistenceHelper restores the stored ID when a passenger is
    // loaded from SQLite. Mutating a final field by reflection is being phased
    // out in recent JDKs, so the field is intentionally left non-final.
    private int passengerID;
    private String passengerName;
    private int age;
    private Gender gender;
    private String mobileNumber;

    private static int nextPassengerID = 1001; // FOR GENERATING PASSENGER ID'S

    // CONSTRUCTOR
    public Passenger(String passengerName, int age, Gender gender, String mobileNumber)
    {
        //Validations
        if (passengerName == null || passengerName.trim().isEmpty())
            throw new IllegalArgumentException("Passenger name cannot be empty.");
        if (age <= 0 || age > MAX_AGE)
            throw new IllegalArgumentException("Age must be between 1 and " + MAX_AGE + ".");
        if (gender == null)
            throw new IllegalArgumentException("Gender cannot be null.");
        if (mobileNumber == null || !isValidMobileNumber(mobileNumber.trim()))
            throw new IllegalArgumentException("Mobile number must contain exactly " + MOBILE_DIGITS + " digits.");

        this.passengerID = nextPassengerID++;
        this.passengerName = passengerName.trim();
        this.age = age;
        this.gender = gender;
        this.mobileNumber = mobileNumber.trim();
    }

    // A MOBILE NUMBER IS EXACTLY 10 DIGITS (LETTERS AND SYMBOLS ARE REJECTED)
    private static boolean isValidMobileNumber(String number)
    {
        if (number.length() != MOBILE_DIGITS)
            return false;
        for (int i = 0; i < number.length(); i++)
        {
            char c = number.charAt(i);
            if (c < '0' || c > '9')
                return false;
        }
        return true;
    }

    // DISPLAY METHOD
    @Override
    public String toString()
    {
        return "Passenger ID: " + passengerID + "\nName: " + passengerName
             + "\nAge: " + age + "\nGender: " + gender + "\nMobile Number: " + mobileNumber;
    }

    // ACCESSOR METHODS
    public int getPassengerID()
    {
        return passengerID;
    }
    public String getPassengerName()
    {
        return passengerName;
    }
    public int getAge()
    {
        return age;
    }
    public Gender getGender()
    {
        return gender;
    }
    public String getMobileNumber()
    {
        return mobileNumber;
    }
}
