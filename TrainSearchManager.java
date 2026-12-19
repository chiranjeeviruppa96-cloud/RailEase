import java.util.ArrayList;
import java.util.List;

public class TrainSearchManager
{
    private final List<Train> trains;

    // CONSTRUCTOR
    public TrainSearchManager()
    {
        trains = new ArrayList<>();
    }

    // REGISTER A TRAIN
    public synchronized void addTrain(Train train)
    {
        if (train == null)
            throw new IllegalArgumentException("Train cannot be null");
        for (Train existingTrain : trains)
        {
            if (existingTrain == train)
                throw new IllegalArgumentException("Train is already registered");
        }
        trains.add(train);
    }

    // SEARCH TRAINS BETWEEN TWO STATIONS
    public synchronized List<Train> searchTrains(Station source, Station destination)
    {
        if (source == null)
            throw new IllegalArgumentException("Source station cannot be null");
        if (destination == null)
            throw new IllegalArgumentException("Destination station cannot be null");
        if (source == destination)
            throw new IllegalArgumentException("Source and destination cannot be the same");

        List<Train> matchingTrains = new ArrayList<>();
        for (Train train : trains)
        {
            Route route = train.getRoute();
            // SKIP TRAINS THAT DO NOT STOP AT BOTH STATIONS
            // (Route.getDistance() would otherwise throw and abort the whole search)
            if (!route.containsStation(source) || !route.containsStation(destination))
            {
                continue;
            }
            double sourceDistance = route.getDistance(source);
            double destinationDistance = route.getDistance(destination);
            // DESTINATION MUST COME AFTER SOURCE
            if (destinationDistance > sourceDistance)
            {
                matchingTrains.add(train);
            }
        }

        return matchingTrains;
    }

    // DISPLAY SEARCH RESULTS
    public void displaySearchResults(List<Train> matchingTrains)
    {
        if (matchingTrains == null)
            throw new IllegalArgumentException("Train list cannot be null");
        if (matchingTrains.isEmpty())
        {
            System.out.println("No trains found for the requested journey.");
            return;
        }
        System.out.println("\n========== AVAILABLE TRAINS ==========");
        for (int i = 0; i < matchingTrains.size(); i++)
        {
            Train train = matchingTrains.get(i);

            System.out.println("\nOption: " + (i + 1));
            System.out.println(
                "Train Number : " + train.getTrainNumber());
            System.out.println(
                "Train Name   : " + train.getTrainName());
            System.out.println(
                "Departure    : " + train.getDepartureTime());
        }
        System.out.println("\n======================================");
    }

    // CLEAR REGISTERED TRAINS BEFORE REFRESHING
    public synchronized void clearTrains()
    {
        trains.clear();
    }

    // GET ALL REGISTERED TRAINS
    public synchronized List<Train> getAllTrains()
    {
        return new ArrayList<>(trains);
    }
}