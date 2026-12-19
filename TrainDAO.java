import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Database operations for trains, including their coaches and seats. */
public class TrainDAO {
    /** Saves a train and all attached coaches/seats atomically. Its route must already be saved. */
    public boolean addTrain(Train train) throws SQLException {
        if (train == null) throw new IllegalArgumentException("Train cannot be null.");
        String sql = "INSERT INTO trains(train_id, train_number, train_name, route_id, average_speed, departure_time) VALUES(?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, train.getTrainID()); ps.setString(2, train.getTrainNumber());
                    ps.setString(3, train.getTrainName()); ps.setInt(4, train.getRoute().getRouteID());
                    ps.setDouble(5, train.getAverageSpeed()); ps.setString(6, train.getDepartureTime().toString());
                    ps.executeUpdate();
                }
                for (Coach coach : train.getCoaches()) CoachDAO.insertCoach(c, train.getTrainID(), coach);
                c.commit(); return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    public Train getTrainByID(int trainID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) { return loadTrain(c, trainID); }
    }

    public List<Train> getAllTrains() throws SQLException {
        List<Train> trains = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT train_id FROM trains ORDER BY train_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Train train = loadTrain(c, rs.getInt("train_id"));
                if (train != null) trains.add(train);
            }
        }
        return trains;
    }

    public List<Train> getTrainsByRoute(int routeID) throws SQLException {
        List<Train> trains = new ArrayList<>();
        try (Connection c = DatabaseManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT train_id FROM trains WHERE route_id = ? ORDER BY train_id")) {
            ps.setInt(1, routeID);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Train train = loadTrain(c, rs.getInt("train_id"));
                    if (train != null) trains.add(train);
                }
            }
        }
        return trains;
    }

    public boolean updateTrain(Train train) throws SQLException {
        if (train == null) throw new IllegalArgumentException("Train cannot be null.");
        String sql = "UPDATE trains SET train_number = ?, train_name = ?, route_id = ?, average_speed = ?, departure_time = ? WHERE train_id = ?";
        try (Connection c = DatabaseManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, train.getTrainNumber()); ps.setString(2, train.getTrainName());
            ps.setInt(3, train.getRoute().getRouteID()); ps.setDouble(4, train.getAverageSpeed());
            ps.setString(5, train.getDepartureTime().toString()); ps.setInt(6, train.getTrainID());
            return ps.executeUpdate() == 1;
        }
    }

    public boolean deleteTrain(int trainID) throws SQLException {
        try (Connection c = DatabaseManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Child rows are removed first. Existing reservations/allocations
                // intentionally prevent deletion through foreign-key restrictions.
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM seats WHERE coach_id IN (SELECT coach_id FROM coaches WHERE train_id = ?)")) {
                    ps.setInt(1, trainID); ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM coaches WHERE train_id = ?")) {
                    ps.setInt(1, trainID); ps.executeUpdate();
                }
                int count;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM trains WHERE train_id = ?")) {
                    ps.setInt(1, trainID); count = ps.executeUpdate();
                }
                c.commit(); return count == 1;
            } catch (SQLException | RuntimeException e) {
                c.rollback(); throw e;
            } finally { c.setAutoCommit(true); }
        }
    }

    private Train loadTrain(Connection c, int trainID) throws SQLException {
        String sql = "SELECT train_id, train_number, train_name, route_id, average_speed, departure_time FROM trains WHERE train_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, trainID);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Route route = new RouteDAO().getRouteByID(rs.getInt("route_id"));
                if (route == null) throw new SQLException("Train references a route that does not exist.");
                int counterBefore = PersistenceHelper.readCounter(Train.class, "nextTrainID");
                Train train;
                try {
                    train = new Train(rs.getString("train_number"), rs.getString("train_name"), route,
                            rs.getDouble("average_speed"), LocalTime.parse(rs.getString("departure_time")));
                } catch (RuntimeException e) {
                    throw new SQLException("Invalid train data stored in database (train ID " + trainID + ").", e);
                }
                PersistenceHelper.adoptPersistedID(train, "trainID", rs.getInt("train_id"),
                        Train.class, "nextTrainID", counterBefore);
                for (Coach coach : new CoachDAO().getCoachesForTrain(trainID)) train.addCoach(coach);
                return train;
            }
        }
    }
}
