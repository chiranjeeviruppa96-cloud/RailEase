import java.util.*;

public class Route 
{
    private int routeID;
    private String routeName;
    private LinkedHashMap<Station, Double> stations; 
    private List<Segment> segments;

    private static int nextRouteID = 101;

    // CONSTRUCTOR
    public Route(String routeName) 
    {
        this.routeID=nextRouteID++;
        this.routeName = routeName;
        this.stations = new LinkedHashMap<>();
        this.segments = new ArrayList<>();
    }

    // ADD STATIONS AND CUMULATIVE DISTANCES
    public void addStation(Station station, double cumulativeDistance) 
    {
        if (station == null)
        {
            throw new IllegalArgumentException("Station cannot be null.");
        }
        if (cumulativeDistance < 0) 
        {
            throw new IllegalArgumentException("Distance cannot be negative.");
        }
        // A station can appear only once on a route. Without this guard, put()
        // would silently overwrite the distance while keeping the old position.
        if (stations.containsKey(station))
        {
            throw new IllegalArgumentException("Station already belongs to this route.");
        }
        // Make sure distance is greater than the previous station
        if (!stations.isEmpty()) 
        {
            double lastDistance = 0;
            for (double distance : stations.values()) 
            {
                lastDistance = distance;
            }
            if (cumulativeDistance <= lastDistance) 
            {
                throw new IllegalArgumentException("Cumulative distance must be greater than the previous station.");
            }
        }
        stations.put(station, cumulativeDistance);
    }

    // REMOVE STATION
    public void removeStation(Station station) 
    {
        stations.remove(station);
    }

    // COMPLETE ROUTE
    public void completeRoute()
    {
        generateSegments();
    }

    // GENERATE SEGMENTS
    // Segments that did not change (same ID, stations and distance) are REUSED
    // instead of being recreated. Seat allocations refer to Segment objects, so
    // calling completeRoute() again must never silently replace them.
    private void generateSegments() 
    {
        List<Segment> previousSegments = new ArrayList<>(segments);
        segments.clear();
        Station previousStation = null;
        double previousDistance = 0;
        int segmentID = 1;

        for (Map.Entry<Station, Double> entry : stations.entrySet()) 
        {
            Station currentStation = entry.getKey();
            double currentDistance = entry.getValue();
            if (previousStation != null) 
            {
                double segmentDistance = currentDistance - previousDistance;
                segments.add(reuseOrCreateSegment(previousSegments, segmentID++,
                        previousStation, currentStation, segmentDistance));
            }
            previousStation = currentStation;
            previousDistance = currentDistance;
        }
    }

    // FIND AN IDENTICAL EXISTING SEGMENT, OTHERWISE CREATE A NEW ONE
    private Segment reuseOrCreateSegment(List<Segment> candidates, int segmentID,
            Station from, Station to, double distance)
    {
        for (Segment candidate : candidates)
        {
            if (candidate.getSegmentID() == segmentID
                    && candidate.getFromStation() == from
                    && candidate.getToStation() == to
                    && Double.compare(candidate.getDistance(), distance) == 0)
            {
                return candidate;
            }
        }
        return new Segment(segmentID, from, to, distance);
    }

    // CHECK WHETHER A STATION BELONGS TO THIS ROUTE
    public boolean containsStation(Station station) 
    {
        return station != null && stations.containsKey(station);
    }

    // FIND STATION USING STATION CODE
    public Station findStation(String stationCode) 
    {
        for (Station station : stations.keySet()) 
        {
            if (station.getStationCode().equals(stationCode)) 
            {
                return station;
            }
        }
        return null;
    }

    // GET CUMULATIVE DISTANCE OF A STATION
    public double getDistance(Station station) 
    {
        Double distance = stations.get(station);
        if (distance == null) 
        {
            throw new IllegalArgumentException("Station does not belong to this route.");
        }
        return distance;
    }

    // GET LAST STATION IN ROUTE
    private Station getLastStation() 
    {
        Station lastStation = null;
        for (Station station : stations.keySet()) 
        {
            lastStation = station;
        }
        return lastStation;
    }

    // DISPLAY METHOD
    public void displayRoute() 
    {
        for (var entry : stations.entrySet()) 
        {
            Station station = entry.getKey();
            double distance = entry.getValue();
            System.out.print(station.getStationCode() +" (" + distance + " km)");
            if (entry.getKey() != getLastStation()) 
            {
                System.out.print(" → ");
            }
        }
        System.out.println();
    }

    // ACCESSOR METHODS
    public int getRouteID() 
    {
        return routeID;
    }
    public String getRouteName() 
    {
        return routeName;
    }
    public LinkedHashMap<Station, Double> getStations() 
    {
        return stations;
    }
    public List<Segment> getSegments()
    {
        return segments;
    }
}