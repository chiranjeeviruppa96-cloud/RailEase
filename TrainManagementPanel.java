import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class TrainManagementPanel extends JPanel {

    private JTextField trainNumberField;
    private JTextField trainNameField;
    private JTextField averageSpeedField;
    private JTextField departureTimeField;

    private JComboBox<Route> routeComboBox;

    private DefaultTableModel tableModel;
    private UITheme.ModernTable trainTable;
    private JLabel countBadge;

    private static final DateTimeFormatter TIME_FORMATTER =
        DateTimeFormatter.ofPattern("HH:mm");

    public TrainManagementPanel() {

        setLayout(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Train Management",
                "Register trains and associate them with railway routes."), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);

        refreshRouteComboBox();
        refreshTrainTable();
    }

    // Main content
    private JPanel createMainContent() {

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        content.add(createTrainForm(), BorderLayout.NORTH);
        content.add(createTrainTable(), BorderLayout.CENTER);

        return content;
    }

    // Train registration form
    private JPanel createTrainForm() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(0, 14), 20);
        card.add(UITheme.sectionTitle("Register a Train"), BorderLayout.NORTH);

        trainNumberField = UITheme.field(10, "e.g. 12723");
        trainNameField = UITheme.field(10, "e.g. Telangana Express");
        averageSpeedField = UITheme.field(10, "e.g. 85");
        departureTimeField = UITheme.field(10, "HH:mm  e.g. 06:30");
        departureTimeField.setToolTipText("Enter departure time in HH:mm format, e.g. 06:30");

        routeComboBox = new JComboBox<>();
        UITheme.styleCombo(routeComboBox, r -> r.getRouteID() + "  \u00B7  " + r.getRouteName(), "No routes available");

        JButton clearButton = UITheme.button("Clear", UITheme.Variant.SECONDARY);
        JButton addButton = UITheme.button("Add Train", UITheme.Variant.PRIMARY);
        clearButton.addActionListener(event -> clearForm());
        addButton.addActionListener(event -> addTrain());

        UITheme.FormGrid grid = new UITheme.FormGrid(3);
        grid.row(UITheme.labeled("Train Number", trainNumberField),
                 UITheme.labeled("Train Name", trainNameField),
                 UITheme.labeled("Select Route", routeComboBox));
        grid.row(UITheme.labeled("Average Speed (km/h)", averageSpeedField),
                 UITheme.labeled("Departure Time (HH:mm)", departureTimeField));
        grid.actions(clearButton, addButton);
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    // Train table
    private JPanel createTrainTable() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(), 20);

        countBadge = UITheme.badge("0 trains", UITheme.NAVY_700, UITheme.INFO_BG);
        JButton refreshButton = UITheme.button("Refresh", UITheme.Variant.GHOST, UITheme.Glyph.REFRESH);
        refreshButton.addActionListener(event -> {
            refreshRouteComboBox();
            refreshTrainTable();
        });
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        trailing.setOpaque(false);
        trailing.add(countBadge);
        trailing.add(refreshButton);
        card.add(UITheme.tableHeader("Registered Trains", trailing), BorderLayout.NORTH);

        tableModel = UITheme.tableModel("Train ID", "Train No.", "Train Name", "Route",
                "Avg Speed", "Departure", "Coaches");
        trainTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(trainTable);
        trainTable.setEmptyMessage("No trains registered yet.");
        UITheme.columnWidth(trainTable, 0, 70);
        UITheme.columnWidth(trainTable, 2, 200);
        UITheme.columnWidth(trainTable, 6, 70);

        card.add(UITheme.scroll(trainTable), BorderLayout.CENTER);
        return card;
    }

    // Register a train
    private void addTrain() {

        try {

            String trainNumber =
                trainNumberField.getText().trim();

            String trainName =
                trainNameField.getText().trim();

            String speedText =
                averageSpeedField.getText().trim();

            String timeText =
                departureTimeField.getText().trim();

            Route selectedRoute =
                (Route) routeComboBox.getSelectedItem();

            if (trainNumber.isEmpty()
                    || trainName.isEmpty()
                    || speedText.isEmpty()
                    || timeText.isEmpty()) {

                throw new IllegalArgumentException(
                    "Please fill in all train details."
                );
            }

            if (selectedRoute == null) {

                throw new IllegalArgumentException(
                    "Please create and select a route first."
                );
            }

            if (selectedRoute.getStations().size() < 2
                    || selectedRoute.getSegments().isEmpty()) {

                throw new IllegalArgumentException(
                    "Complete the selected route and generate its "
                    + "segments before assigning a train."
                );
            }

            double averageSpeed =
                Double.parseDouble(speedText);

            if (!Double.isFinite(averageSpeed)
                    || averageSpeed <= 0) {

                throw new IllegalArgumentException(
                    "Average speed must be a positive, finite number."
                );
            }

            LocalTime departureTime =
                LocalTime.parse(timeText, TIME_FORMATTER);

            // Check duplicate train numbers
            for (Train existingTrain : RailEaseData.getTrains()) {

                if (existingTrain.getTrainNumber()
                        .equalsIgnoreCase(trainNumber)) {

                    throw new IllegalArgumentException(
                        "A train with this number already exists."
                    );
                }
            }

            // Use the existing finalized Train class
            Train train = new Train(
                trainNumber,
                trainName,
                selectedRoute,
                averageSpeed,
                departureTime
            );

            if (!new TrainDAO().addTrain(train)) throw new java.sql.SQLException("Train was not saved.");
            RailEaseData.addTrain(train);

            refreshTrainTable();
            clearForm();

            UITheme.info(this, "Train Registered",
                    "Train registered successfully!\nGenerated Train ID: " + train.getTrainID());

        } catch (java.sql.SQLException exception) {
            showError("Could not save train to SQLite: " + UITheme.friendlyDbMessage(exception));
        } catch (NumberFormatException exception) {

            showError("Please enter a valid numeric average speed.");

        } catch (java.time.format.DateTimeParseException exception) {

            showError("Invalid departure time. Use HH:mm format, "
                + "for example 06:30 or 18:45.");

        } catch (IllegalArgumentException exception) {

            showError(exception.getMessage());
        }
    }

    // Refresh route selector
    public void refreshRouteComboBox() {

        Route previouslySelected =
            (Route) routeComboBox.getSelectedItem();

        routeComboBox.removeAllItems();
        for (Route route : RailEaseData.getRoutes()) {

            routeComboBox.addItem(route);
        }

        if (previouslySelected != null) {

            routeComboBox.setSelectedItem(previouslySelected);
        }
    }

    // Refresh registered trains
    public void refreshTrainTable() {

        tableModel.setRowCount(0);
        for (Train train : RailEaseData.getTrains()) {

            tableModel.addRow(new Object[] {
                train.getTrainID(),
                train.getTrainNumber(),
                train.getTrainName(),
                train.getRoute().getRouteName(),
                train.getAverageSpeed() + " km/h",
                train.getDepartureTime().format(TIME_FORMATTER),
                train.getCoachCount()
            });
        }

        int n = tableModel.getRowCount();
        countBadge.setText(n + (n == 1 ? " train" : " trains"));
    }

    // Clear registration form
    private void clearForm() {

        trainNumberField.setText("");
        trainNameField.setText("");
        averageSpeedField.setText("");
        departureTimeField.setText("");
    }

    private void showError(String message) {

        UITheme.error(this, "Invalid Train Details", message);
    }
}
