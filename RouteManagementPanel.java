import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RouteManagementPanel extends JPanel {

    private JTextField routeNameField;
    private JTextField distanceField;

    private JComboBox<Station> stationComboBox;
    private JComboBox<Route> routeComboBox;

    private DefaultTableModel stationTableModel;
    private DefaultTableModel routeTableModel;
    private DefaultTableModel segmentTableModel;

    private UITheme.ModernTable stationTable;
    private UITheme.ModernTable routeTable;
    private UITheme.ModernTable segmentTable;

    private JLabel selectedRouteBadge;

    private Route currentRoute;

    public RouteManagementPanel() {

        setLayout(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Route Management",
                "Create railway routes, add stations, and generate segments."), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);

        refreshStationComboBox();
        refreshRouteComboBox();
        refreshRouteTable();
    }

    // Main content
    private JPanel createMainContent() {

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setOpaque(false);

        content.add(createRouteForm(), BorderLayout.NORTH);
        content.add(createDetailsPanel(), BorderLayout.CENTER);

        return content;
    }

    // Route creation and station addition form
    private JPanel createRouteForm() {

        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        // ---- Step 1: create
        UITheme.Card create = new UITheme.Card(new BorderLayout(0, 14), 18);
        create.add(UITheme.sectionTitle("1  \u00B7  New Route"), BorderLayout.NORTH);
        routeNameField = UITheme.field(14, "e.g. Hyderabad - Tirupati");
        JButton createRouteButton = UITheme.button("Create Route", UITheme.Variant.PRIMARY);
        createRouteButton.addActionListener(event -> createRoute());
        routeNameField.addActionListener(event -> createRoute());
        UITheme.FormGrid createGrid = new UITheme.FormGrid(1);
        createGrid.row(UITheme.labeled("Route Name", routeNameField));
        createGrid.actions(createRouteButton);
        create.add(createGrid, BorderLayout.CENTER);

        // ---- Step 2: build
        UITheme.Card build = new UITheme.Card(new BorderLayout(0, 14), 18);
        build.add(UITheme.sectionTitle("2  \u00B7  Build the Route"), BorderLayout.NORTH);

        stationComboBox = new JComboBox<>();
        UITheme.styleCombo(stationComboBox, s -> s.getStationCode() + "  \u00B7  " + s.getStationName(), "No stations available");
        distanceField = UITheme.field(8, "Cumulative km, e.g. 120");
        routeComboBox = new JComboBox<>();
        UITheme.styleCombo(routeComboBox, r -> r.getRouteID() + "  \u00B7  " + r.getRouteName(), "No routes available");

        JButton viewRouteButton = UITheme.button("View Route", UITheme.Variant.SECONDARY);
        JButton addStationButton = UITheme.button("Add Station", UITheme.Variant.PRIMARY);
        JButton completeRouteButton = UITheme.button("Complete Route", UITheme.Variant.GOLD);
        viewRouteButton.addActionListener(event -> viewSelectedRoute());
        addStationButton.addActionListener(event -> addStationToRoute());
        completeRouteButton.addActionListener(event -> completeSelectedRoute());

        UITheme.FormGrid buildGrid = new UITheme.FormGrid(3);
        buildGrid.row(UITheme.labeled("Select Route", routeComboBox),
                      UITheme.labeled("Select Station", stationComboBox),
                      UITheme.labeled("Distance (km)", distanceField));
        buildGrid.actions(viewRouteButton, addStationButton, completeRouteButton);
        build.add(buildGrid, BorderLayout.CENTER);

        gbc.gridx = 0; gbc.weightx = 0.3; gbc.ipadx = 90; gbc.insets = new Insets(0, 0, 0, 8);
        row.add(create, gbc);
        gbc.gridx = 1; gbc.weightx = 0.7; gbc.ipadx = 0; gbc.insets = new Insets(0, 8, 0, 0);
        row.add(build, gbc);
        return row;
    }

    // Tables for route details
    private JPanel createDetailsPanel() {

        stationTableModel = UITheme.tableModel("Stop", "Code", "Station Name", "Distance (km)");
        routeTableModel = UITheme.tableModel("ID", "Route Name", "Stops", "Total km");
        segmentTableModel = UITheme.tableModel("#", "From Station", "To Station", "Distance (km)");

        stationTable = new UITheme.ModernTable(stationTableModel);
        routeTable = new UITheme.ModernTable(routeTableModel);
        segmentTable = new UITheme.ModernTable(segmentTableModel);

        styleTable(stationTable, "Choose a route and press View Route to see its stations.");
        styleTable(routeTable, "No routes yet. Create one above.");
        styleTable(segmentTable, "Segments appear once a route has two or more stations.");
        UITheme.columnWidth(stationTable, 0, 50);
        UITheme.columnWidth(segmentTable, 0, 56);
        UITheme.columnWidth(routeTable, 0, 66);
        UITheme.columnWidth(routeTable, 1, 150);
        UITheme.columnWidth(routeTable, 2, 90);
        UITheme.columnWidth(routeTable, 3, 110);

        // Clicking a registered route loads its stations and segments.
        routeTable.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) return;
            int viewRow = routeTable.getSelectedRow();
            if (viewRow < 0) return;
            int routeID = (Integer) routeTableModel.getValueAt(routeTable.convertRowIndexToModel(viewRow), 0);
            for (Route route : RailEaseData.getRoutes()) {
                if (route.getRouteID() == routeID) {
                    routeComboBox.setSelectedItem(route);
                    viewSelectedRoute();
                    break;
                }
            }
        });

        JPanel details = new JPanel(new GridBagLayout());
        details.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridheight = 2; gbc.weightx = 0.5;
        gbc.insets = new Insets(0, 0, 0, 8);
        details.add(createTablePanel("Registered Routes", routeTable, null), gbc);

        selectedRouteBadge = UITheme.badge("No route selected", UITheme.TEXT_MUTED, UITheme.PAGE_BG);
        gbc.gridx = 1; gbc.gridheight = 1; gbc.weightx = 0.5;
        gbc.insets = new Insets(0, 8, 8, 0);
        details.add(createTablePanel("Stations in Selected Route", stationTable, selectedRouteBadge), gbc);

        gbc.gridy = 1; gbc.insets = new Insets(8, 8, 0, 0);
        details.add(createTablePanel("Generated Segments", segmentTable, null), gbc);

        return details;
    }

    private void styleTable(UITheme.ModernTable table, String emptyMessage) {

        UITheme.styleTable(table);
        table.setRowHeight(36);
        table.setEmptyMessage(emptyMessage);
    }

    // Table panel
    private JPanel createTablePanel(String title, JTable table, JComponent trailing) {

        UITheme.Card card = new UITheme.Card(new BorderLayout(), 16);
        card.add(UITheme.tableHeader(title, trailing), BorderLayout.NORTH);
        card.add(UITheme.scroll(table), BorderLayout.CENTER);
        return card;
    }

    // Create a new route
    private void createRoute() {

        String routeName = routeNameField.getText().trim();

        if (routeName.isEmpty()) {

            showError("Route name cannot be empty.");
            return;
        }

        Route route = new Route(routeName);

        try {
            new RouteDAO().saveRoute(route);
        } catch (java.sql.SQLException ex) {
            showError("Could not save route to SQLite: " + UITheme.friendlyDbMessage(ex));
            return;
        }
        RailEaseData.addRoute(route);

        currentRoute = route;

        routeNameField.setText("");

        refreshRouteComboBox();
        refreshRouteTable();

        routeComboBox.setSelectedItem(route);

        refreshStationTable();
        clearSegmentTable();

        UITheme.info(this, "Route Created",
                "Route created successfully.\nRoute ID: " + route.getRouteID()
                + "\n\nNow add at least two stations to it.");
    }

    // Add a station to the current route
    private void addStationToRoute() {

        // Work on the route that is selected in the dropdown.
        Route selected = (Route) routeComboBox.getSelectedItem();
        if (selected != null) {
            currentRoute = selected;
        }

        if (currentRoute == null) {

            showError("Create a route or select an existing route first.");
            return;
        }

        Station station =
            (Station) stationComboBox.getSelectedItem();

        if (station == null) {

            showError("Please register and select a station first.");
            return;
        }

        boolean stationAdded = false;

        try {

            double distance = Double.parseDouble(
                distanceField.getText().trim()
            );

            if (!Double.isFinite(distance) || distance < 0) {

                throw new IllegalArgumentException(
                    "Distance must be a valid non-negative number."
                );
            }

            if (currentRoute.getStations().containsKey(station)) {

                throw new IllegalArgumentException(
                    "This station already belongs to the selected route."
                );
            }

            // The first station must start at distance zero.
            if (currentRoute.getStations().isEmpty() && distance != 0.0) {

                throw new IllegalArgumentException(
                    "The first station must have cumulative distance 0 km."
                );
            }

            currentRoute.addStation(station, distance);
            stationAdded = true;
            new RouteDAO().saveRoute(currentRoute);

            distanceField.setText("");

            refreshStationTable();
            refreshRouteTable();
            refreshSegmentTable();

            UITheme.info(this, "Station Added", station.getStationName()
                + " was added to " + currentRoute.getRouteName() + ".");

        } catch (java.sql.SQLException exception) {
            // The database refused the change, so undo it in memory too. Otherwise the screen
            // would show a station that was never saved.
            if (stationAdded) {
                currentRoute.removeStation(station);
                currentRoute.completeRoute();
            }
            refreshStationTable();
            refreshSegmentTable();
            showError("Could not save route station to SQLite: " + UITheme.friendlyDbMessage(exception));
        } catch (NumberFormatException exception) {

            showError("Please enter a valid numeric distance.");

        } catch (IllegalArgumentException exception) {

            showError(exception.getMessage());
        }
    }

    // Select and display an existing route
    private void viewSelectedRoute() {

        Route selectedRoute =
            (Route) routeComboBox.getSelectedItem();

        if (selectedRoute == null) {

            showError("Please create or select a route.");
            return;
        }

        currentRoute = selectedRoute;

        refreshStationTable();
        refreshSegmentTable();
    }

    // Complete the route and generate segments
    private void completeSelectedRoute() {

        Route selectedRoute =
            (Route) routeComboBox.getSelectedItem();

        if (selectedRoute == null) {

            showError("Please select a route.");
            return;
        }

        if (selectedRoute.getStations().size() < 2) {

            showError(
                "A route needs at least two stations to generate segments."
            );

            return;
        }

        currentRoute = selectedRoute;

        selectedRoute.completeRoute();
        try {
            new RouteDAO().saveRoute(selectedRoute);
        } catch (java.sql.SQLException ex) {
            showError("Could not save completed route: " + UITheme.friendlyDbMessage(ex));
            return;
        }

        refreshStationTable();
        refreshSegmentTable();
        refreshRouteTable();

        UITheme.info(this, "Route Completed",
            "Route completed successfully.\n"
                + selectedRoute.getSegments().size()
                + " segments generated.");
    }

    // Refresh station selector
    public void refreshStationComboBox() {

        stationComboBox.removeAllItems();

        for (Station station : RailEaseData.getStations()) stationComboBox.addItem(station);
    }

    // Refresh route selector
    public void refreshRouteComboBox() {

        Route previouslySelected = currentRoute;

        routeComboBox.removeAllItems();

        for (Route route : RailEaseData.getRoutes()) routeComboBox.addItem(route);

        if (previouslySelected != null) {

            routeComboBox.setSelectedItem(previouslySelected);
        }
    }

    // Display stations and cumulative distances
    public void refreshStationTable() {

        clearStationTable();

        if (currentRoute == null) {
            selectedRouteBadge.setText("No route selected");
            selectedRouteBadge.setForeground(UITheme.TEXT_MUTED);
            selectedRouteBadge.setBackground(UITheme.PAGE_BG);
            return;
        }

        selectedRouteBadge.setText(currentRoute.getRouteID() + "  \u00B7  " + currentRoute.getRouteName());
        selectedRouteBadge.setForeground(UITheme.GOLD_DARK);
        selectedRouteBadge.setBackground(UITheme.GOLD_SOFT);

        int stop = 1;
        for (Map.Entry<Station, Double> entry :
                currentRoute.getStations().entrySet()) {

            Station station = entry.getKey();

            stationTableModel.addRow(new Object[] {
                stop++,
                station.getStationCode(),
                station.getStationName(),
                entry.getValue()
            });
        }
    }

    // Display registered routes
    public void refreshRouteTable() {

        routeTableModel.setRowCount(0);
        for (Route route : RailEaseData.getRoutes()) {

            double totalDistance = 0;

            if (!route.getStations().isEmpty()) {

                List<Double> distances = new ArrayList<>(
                    route.getStations().values()
                );

                totalDistance =
                    distances.get(distances.size() - 1);
            }

            routeTableModel.addRow(new Object[] {
                route.getRouteID(),
                route.getRouteName(),
                route.getStations().size(),
                totalDistance
            });
        }
    }

    // Display generated segments
    public void refreshSegmentTable() {

        clearSegmentTable();

        if (currentRoute == null) {
            return;
        }

        for (Segment segment : currentRoute.getSegments()) {

            segmentTableModel.addRow(new Object[] {
                segment.getSegmentID(),
                segment.getFromStation().getStationName(),
                segment.getToStation().getStationName(),
                segment.getDistance()
            });
        }
    }

    private void clearStationTable() {

        stationTableModel.setRowCount(0);
    }

    private void clearSegmentTable() {

        segmentTableModel.setRowCount(0);
    }

    private void showError(String message) {

        UITheme.error(this, "Invalid Operation", message);
    }
}
