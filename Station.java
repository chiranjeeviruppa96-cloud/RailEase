public class Station 
{
    // STATION TYPES
    public enum StationType 
    {
        CENTRAL('C'),JUNCTION('J'),TERMINAL('T'),MAIN('M'),HALT('H');

        private final char code;
        StationType(char code) 
        {
            this.code = code;
        }
        public char getCode() 
        {
            return code;
        }
    }

    private int stationID;
    private String stationCode;
    private String stationName;
    private StationType stationType;

    // CONSTRUCTOR
    public Station(int stationID, String stationCode,String stationName, StationType stationType) 
    {
        if (stationCode == null || stationCode.isEmpty()) 
        {
            throw new IllegalArgumentException("Station code cannot be empty.");
        }
        if (stationName == null || stationName.trim().isEmpty()) 
        {
            throw new IllegalArgumentException("Station name cannot be empty.");
        }
        if (stationType == null) 
        {
            throw new IllegalArgumentException("Station type cannot be null.");
        }
        // Last character must match station type
        char lastCharacter = stationCode.charAt(stationCode.length() - 1);
        if (lastCharacter != stationType.getCode()) 
        {
            throw new IllegalArgumentException("Station code must end with '"+ stationType.getCode() + "'.");
        }

        this.stationID = stationID;
        this.stationCode = stationCode;
        this.stationName = stationName;
        this.stationType = stationType;
    }

    // DISPLAY METHOD
    public void displayStationDetails() 
    {
        System.out.println("Station ID   : " + stationID);
        System.out.println("Station Code : " + stationCode);
        System.out.println("Station Name : " + stationName);
        System.out.println("Station Type : " + stationType);
    }

    // ACCESSOR METHODS
    public int getStationID() 
    {
        return stationID;
    }
    public String getStationCode() 
    {
        return stationCode;
    }
    public String getStationName() 
    {
        return stationName;
    }
    public StationType getStationType() 
    {
        return stationType;
    }
}