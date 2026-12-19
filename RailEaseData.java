import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Shared application cache. SQLite is the source of truth; these lists are refreshed from DAOs. */
public class RailEaseData {
    private static final List<Station> stations = new ArrayList<>();
    private static final List<Route> routes = new ArrayList<>();
    private static final List<Train> trains = new ArrayList<>();
    private static final List<Passenger> passengers = new ArrayList<>();

    private RailEaseData() {}

    /** Loads all persistent entities in dependency order. Call once before creating GUI panels. */
    public static synchronized void loadFromDatabase() throws SQLException {
        // Load in dependency order and publish each parent collection before loading children.
        // RouteDAO must reuse these Station instances because Station uses object identity.
        List<Station> loadedStations = new StationDAO().getAllStations();
        stations.clear();
        stations.addAll(loadedStations);

        List<Route> loadedRoutes = new RouteDAO().getAllRoutes();
        routes.clear();
        routes.addAll(loadedRoutes);

        // TrainDAO loads each train's route through RouteDAO, which now reuses the same
        // cached Station objects as the station selectors.
        List<Train> loadedTrains = new TrainDAO().getAllTrains();
        trains.clear();
        trains.addAll(loadedTrains);

        List<Passenger> loadedPassengers = new PassengerDAO().getAllPassengers();
        passengers.clear();
        passengers.addAll(loadedPassengers);
    }

    public static List<Station> getStations() { return stations; }
    public static void addStation(Station station) { stations.add(station); }
    public static List<Route> getRoutes() { return routes; }
    public static void addRoute(Route route) {
        if (routes.stream().noneMatch(r -> r.getRouteID() == route.getRouteID())) routes.add(route);
    }
    public static List<Train> getTrains() { return trains; }
    public static void addTrain(Train train) {
        if (trains.stream().noneMatch(t -> t.getTrainID() == train.getTrainID())) trains.add(train);
    }
    public static List<Passenger> getPassengers() { return passengers; }
    public static void addPassenger(Passenger passenger) {
        if (passenger == null) throw new IllegalArgumentException("Passenger cannot be null.");
        if (passengers.stream().noneMatch(p -> p.getPassengerID() == passenger.getPassengerID())) passengers.add(passenger);
    }
}
