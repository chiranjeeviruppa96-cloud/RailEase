import java.util.*;
import java.time.*;

public class Train 
{
    private int trainID;
    private String trainNumber;
    private String trainName;
    private Route route;
    private double averageSpeed;
    private LocalTime departureTime;
    private List<Coach> coaches = new ArrayList<>();

    private static int nextTrainID=10001; // FOR GENERATING TRAIN ID'S

    // CONSTRUCTOR
    public Train(String trainNumber, String trainName,Route route, double averageSpeed, LocalTime departureTime) 
    {
        // Validations
        if (trainNumber == null || trainNumber.isEmpty()) 
        {
            throw new IllegalArgumentException("Train number cannot be empty.");
        }
        if (trainName == null || trainName.isEmpty()) 
        {
            throw new IllegalArgumentException("Train name cannot be empty.");
        }
        if (route == null) 
        {
            throw new IllegalArgumentException("Route cannot be null.");
        }
        if (averageSpeed <= 0) 
        {
            throw new IllegalArgumentException("Average speed must be greater than zero.");
        }
        if (departureTime == null) 
        {
            throw new IllegalArgumentException("Departure time cannot be null.");
        }

        this.trainID = nextTrainID++;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.route = route;
        this.averageSpeed = averageSpeed;
        this.departureTime = departureTime;
    }

    // ADD COACHES
    public void addCoach(Coach coach)
    {
        if (coach == null)
            throw new IllegalArgumentException("Coach cannot be null");
        for (Coach existingCoach : coaches)
        {
            if (existingCoach.getCoachID() == coach.getCoachID())
            throw new IllegalArgumentException("Duplicate coach ID");

            if (existingCoach.getCoachNumber().equals(coach.getCoachNumber()))
            throw new IllegalArgumentException("Duplicate coach number");
        }
        coaches.add(coach);
    }

    // GET TRAVEL DURATION FROM ROUTE START TO A STATION
    public Duration getTravelDuration(Station station) 
    {
        double distance = route.getDistance(station);
        double hours = distance / averageSpeed;
        long seconds = Math.round(hours * 3600);
        return Duration.ofSeconds(seconds);
    }

    // GET TRAVEL DURATION BETWEEN TWO STATIONS
    public Duration getTravelDuration(Station fromStation,Station toStation) 
    {
        double fromDistance = route.getDistance(fromStation);
        double toDistance = route.getDistance(toStation);
        if (toDistance <= fromDistance) 
        {
            throw new IllegalArgumentException("To station must come after from station in the route.");
        }
        double distance = toDistance - fromDistance;
        double hours = distance / averageSpeed;
        long seconds = Math.round(hours * 3600);

        return Duration.ofSeconds(seconds);
    }
    
    // GET ARRIVAL TIME AT A STATION
    public LocalTime getArrivalTime(Station station) 
    {
        Duration travelDuration = getTravelDuration(station);
        return departureTime.plus(travelDuration);
    }

    // DISPLAY METHOD
    public void displayTrainDetails() 
    {
        System.out.println("Train ID      : " + trainID);
        System.out.println("Train Number  : " + trainNumber);
        System.out.println("Train Name    : " + trainName);
        System.out.println("Average Speed : " + averageSpeed + " km/h");
        System.out.println("Departure     : " + departureTime);
        System.out.println("Route         : " + route.getRouteName());
    }

    // ACCESSOR METHODS
    public int getTrainID() 
    {
        return trainID;
    }
    public String getTrainNumber() 
    {
        return trainNumber;
    }
    public String getTrainName() 
    {
        return trainName;
    }
    public Route getRoute() 
    {
        return route;
    }
    public double getAverageSpeed() 
    {
        return averageSpeed;
    }
    public LocalTime getDepartureTime() 
    {
        return departureTime;
    }
    public List<Coach> getCoaches() 
    { 
        return new ArrayList<>(coaches); 
    } 
    public int getCoachCount() 
    { 
        return coaches.size(); 
    }
}