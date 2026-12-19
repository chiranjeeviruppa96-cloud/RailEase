public class Segment 
{
    private int segmentID;
    private Station fromStation;
    private Station toStation;
    private double distance;

    // CONSTRUCTOR
    public Segment(int segmentID, Station fromStation,Station toStation, double distance) 
    {
        this.segmentID = segmentID;
        this.fromStation = fromStation;
        this.toStation = toStation;
        this.distance = distance;
    }

    // DISPLAY METHOD
    @Override
    public String toString() 
    {
        return "Segment " + segmentID + ": "+ fromStation.getStationName() + " -> "+ 
                toStation.getStationName()+ " (" + distance + " km)";
    }

    // ACCESSOR METHODS
    public int getSegmentID() 
    {
        return segmentID;
    }
    public Station getFromStation() 
    {
        return fromStation;
    }
    public Station getToStation() 
    {
        return toStation;
    }
    public double getDistance() 
    {
        return distance;
    }
}