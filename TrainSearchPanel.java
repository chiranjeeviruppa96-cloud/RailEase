import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrainSearchPanel extends JPanel {

    private JComboBox<Station> sourceComboBox;
    private JComboBox<Station> destinationComboBox;

    private UITheme.ModernTable trainTable;
    private DefaultTableModel tableModel;
    private JLabel resultLabel;

    private final TrainSearchManager trainSearchManager;
    private final List<Train> displayedTrains = new ArrayList<>();

    // Stations used for the search that produced the table. The dropdowns may change
    // afterwards, but "Check Seats" must always refer to the journey that was searched.
    private Station searchedSource;
    private Station searchedDestination;

    /*
     * Keep one ReservationManager per Train. This is important:
     * creating a new manager every time the user clicks View would lose
     * the allocation state held in memory.
     */
    private static final Map<Train, ReservationManager> RESERVATION_MANAGERS =
            new HashMap<>();

    public TrainSearchPanel() {
        trainSearchManager = new TrainSearchManager();

        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Train Search",
                "Find trains between your selected stations and book seats by segment."), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(createSearchForm(), BorderLayout.NORTH);
        content.add(createResultsTable(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        refreshStations();
    }

    // CREATE SEARCH FORM
    private JComponent createSearchForm() {
        UITheme.Card card = new UITheme.Card(new GridBagLayout(), 20);

        sourceComboBox = new JComboBox<>();
        destinationComboBox = new JComboBox<>();
        styleComboBox(sourceComboBox);
        styleComboBox(destinationComboBox);

        JButton swapButton = UITheme.button("", UITheme.Variant.SECONDARY, UITheme.Glyph.SWAP);
        swapButton.setBorder(new EmptyBorder(9, 12, 9, 12));
        swapButton.setToolTipText("Swap source and destination");
        swapButton.setPreferredSize(new Dimension(46, 38));
        swapButton.addActionListener(e -> {
            Object from = sourceComboBox.getSelectedItem();
            sourceComboBox.setSelectedItem(destinationComboBox.getSelectedItem());
            destinationComboBox.setSelectedItem(from);
        });

        JButton searchButton = UITheme.button("Search Trains", UITheme.Variant.PRIMARY, UITheme.Glyph.SEARCH);
        searchButton.addActionListener(e -> searchTrains());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.SOUTH;
        gbc.gridy = 0;

        gbc.gridx = 0; gbc.weightx = 1; gbc.insets = new Insets(0, 0, 0, 10);
        card.add(UITheme.labeled("Source Station", sourceComboBox), gbc);
        gbc.gridx = 1; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 10);
        card.add(wrapBottom(swapButton), gbc);
        gbc.gridx = 2; gbc.weightx = 1; gbc.insets = new Insets(0, 0, 0, 18);
        card.add(UITheme.labeled("Destination Station", destinationComboBox), gbc);
        gbc.gridx = 3; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(wrapBottom(searchButton), gbc);
        return card;
    }

    /** Aligns a button with the bottom edge of the labelled combo boxes next to it. */
    private JComponent wrapBottom(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(c, BorderLayout.SOUTH);
        return p;
    }

    // CREATE RESULTS TABLE
    private JComponent createResultsTable() {
        UITheme.Card card = new UITheme.Card(new BorderLayout(), 20);

        resultLabel = UITheme.badge("Not searched yet", UITheme.TEXT_MUTED, UITheme.PAGE_BG);
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        trailing.setOpaque(false);
        trailing.add(resultLabel);
        card.add(UITheme.tableHeader("Search Results", trailing), BorderLayout.NORTH);

        String[] columns = {"Train No.", "Train Name", "Departs", "Arrives", "Distance (km)", "Duration", "Seats"};
        tableModel = UITheme.tableModel(6, columns);

        trainTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(trainTable);
        trainTable.setAutoCreateRowSorter(false);   // rows are matched to displayedTrains by position
        trainTable.setEmptyMessage("Choose your source and destination, then press Search Trains.");
        UITheme.columnWidth(trainTable, 0, 100);
        UITheme.columnWidth(trainTable, 1, 200);
        UITheme.columnWidth(trainTable, 4, 120);
        UITheme.columnWidth(trainTable, 6, 150);
        UITheme.buttonColumn(trainTable, 6, "Check Seats", UITheme.Variant.PRIMARY, this::showAvailability);

        card.add(UITheme.scroll(trainTable), BorderLayout.CENTER);
        return card;
    }

    // SEARCH FOR TRAINS
    private void searchTrains() {
        Station source = (Station) sourceComboBox.getSelectedItem();
        Station destination = (Station) destinationComboBox.getSelectedItem();

        if (source == null || destination == null) {
            UITheme.warn(this, "Missing Information", "Please select both source and destination stations.");
            return;
        }

        if (source == destination) {
            UITheme.warn(this, "Invalid Journey", "Source and destination cannot be the same.");
            return;
        }

        tableModel.setRowCount(0);
        displayedTrains.clear();
        searchedSource = null;
        searchedDestination = null;

        try {
            List<Train> matchingTrains =
                    trainSearchManager.searchTrains(source, destination);

            for (Train train : matchingTrains) {
                Route route = train.getRoute();
                double sourceDistance = route.getDistance(source);
                double destinationDistance = route.getDistance(destination);
                double journeyDistance = destinationDistance - sourceDistance;

                long durationMinutes = Math.round(
                        journeyDistance / train.getAverageSpeed() * 60);
                long hours = durationMinutes / 60;
                long minutes = durationMinutes % 60;

                displayedTrains.add(train);
                tableModel.addRow(new Object[] {
                        train.getTrainNumber(),
                        train.getTrainName(),
                        // Times at the CHOSEN stations, not at the route's first station.
                        TicketDialog.clock(train, source),
                        TicketDialog.clock(train, destination),
                        journeyDistance,
                        hours + "h " + minutes + "m",
                        "Check Seats"
                });
            }
            searchedSource = source;
            searchedDestination = destination;

            int n = matchingTrains.size();
            resultLabel.setText(n + (n == 1 ? " train found" : " trains found"));
            resultLabel.setForeground(n > 0 ? UITheme.SUCCESS : UITheme.WARNING);
            resultLabel.setBackground(n > 0 ? UITheme.SUCCESS_BG : UITheme.WARNING_BG);
            trainTable.setEmptyMessage("No trains run between " + source.getStationName()
                    + " and " + destination.getStationName() + " (in that direction).");
            trainTable.repaint();
        } catch (IllegalArgumentException ex) {
            UITheme.warn(this, "Search Error", ex.getMessage());
        }
    }

    // OPEN COACH-WISE AVAILABILITY FOR A SELECTED TRAIN
    private void showAvailability(int row) {
        if (row < 0 || row >= displayedTrains.size())
            return;

        Train train = displayedTrains.get(row);
        Station source = searchedSource;
        Station destination = searchedDestination;

        if (source == null || destination == null)
            return;

        try {
            ReservationManager manager = getReservationManager(train);

            JDialog dialog = new JDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Seat Availability - " + train.getTrainName(),
                    Dialog.ModalityType.APPLICATION_MODAL);

            dialog.setLayout(new BorderLayout());
            dialog.getContentPane().setBackground(UITheme.PAGE_BG);
            dialog.add(createAvailabilityContent(train, manager, source, destination, dialog), BorderLayout.CENTER);

            JButton closeButton = UITheme.button("Close", UITheme.Variant.SECONDARY);
            closeButton.addActionListener(e -> dialog.dispose());
            JPanel bottom = new JPanel(new BorderLayout(12, 0));
            bottom.setOpaque(false);
            bottom.setBorder(new EmptyBorder(0, 26, 20, 26));
            JLabel note = new JLabel("<html><body style='width:430px'>Book directly when a seat is free for the whole journey. "
                    + "If none is, you can choose to try segment-based booking, which may combine seats.</body></html>");
            note.setFont(UITheme.font(Font.PLAIN, 12f));
            note.setForeground(UITheme.TEXT_MUTED);
            bottom.add(note, BorderLayout.CENTER);
            bottom.add(closeButton, BorderLayout.EAST);
            dialog.add(bottom, BorderLayout.SOUTH);

            dialog.setSize(720, 470);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);

        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.warn(this, "Availability Error", ex.getMessage());
        }
    }

    /** The body of the availability dialog (journey summary + coach-type table). */
    private JComponent createAvailabilityContent(Train train, ReservationManager manager,
                                                 Station source, Station destination, JDialog dialog) {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(22, 26, 12, 26));

        // ---- Heading
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Coach Availability");
        title.setFont(UITheme.heading(Font.BOLD, 22f));
        title.setForeground(UITheme.NAVY_900);
        JLabel journey = new JLabel(source.getStationName() + "  \u2192  " + destination.getStationName()
                + "     \u00B7     " + train.getTrainNumber() + "  " + train.getTrainName());
        journey.setFont(UITheme.font(Font.BOLD, 14f));
        journey.setForeground(UITheme.GOLD_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        journey.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(journey);
        page.add(heading, BorderLayout.NORTH);

        // ---- Table
        String[] columns = {"Coach Type", "Total Seats", "Available for Entire Journey", "Action"};
        DefaultTableModel availabilityModel = UITheme.tableModel(3, columns);
        List<Coach.CoachType> displayedCoachTypes = new ArrayList<>();

        for (Coach.CoachType type : Coach.CoachType.values()) {
            int totalSeats = 0;
            for (Coach coach : train.getCoaches()) {
                if (coach.getCoachType() == type) {
                    totalSeats += coach.getSeats().size();
                }
            }

            if (totalSeats > 0) {
                int available = manager.getDirectAvailabilityCount(source, destination, type);

                displayedCoachTypes.add(type);
                availabilityModel.addRow(new Object[] {
                        TicketDialog.coachTypeName(type), totalSeats, available, "Book"
                });
            }
        }

        UITheme.ModernTable availabilityTable = new UITheme.ModernTable(availabilityModel);
        UITheme.styleTable(availabilityTable);
        availabilityTable.setAutoCreateRowSorter(false);
        availabilityTable.setRowHeight(46);
        availabilityTable.setEmptyMessage("This train has no coaches yet. Add coaches under Manage Coaches.");
        availabilityTable.getColumnModel().getColumn(2).setCellRenderer(new AvailabilityRenderer());
        UITheme.columnWidth(availabilityTable, 1, 90);
        UITheme.columnWidth(availabilityTable, 2, 190);
        UITheme.buttonColumn(availabilityTable, 3, "Book Seat", UITheme.Variant.PRIMARY,
                modelRow -> bookCoachType(availabilityTable, displayedCoachTypes, modelRow,
                        train, source, destination, dialog));

        page.add(UITheme.scroll(availabilityTable), BorderLayout.CENTER);
        return page;
    }

    /** "12 available" in green, "None direct" in amber. */
    private static class AvailabilityRenderer extends UITheme.PillRenderer {
        @Override protected UITheme.Pill pill(Object value) {
            int n = value instanceof Number ? ((Number) value).intValue() : 0;
            return n > 0
                    ? new UITheme.Pill(n + " available", UITheme.SUCCESS, UITheme.SUCCESS_BG)
                    : new UITheme.Pill("None direct", UITheme.WARNING, UITheme.WARNING_BG);
        }
    }

    // BOOK A SEAT IN THE CHOSEN COACH TYPE (direct first, segment-based only if the user agrees)
    private void bookCoachType(JTable table, List<Coach.CoachType> coachTypes, int selectedRow,
                               Train train, Station source, Station destination, JDialog parentDialog) {

        if (selectedRow < 0 || selectedRow >= coachTypes.size())
            return;

        Coach.CoachType selectedType = coachTypes.get(selectedRow);
        ReservationManager manager = getReservationManager(train);
        int available = manager.getDirectAvailabilityCount(
                source, destination, selectedType);

        Passenger passenger = choosePassenger(parentDialog);
        if (passenger == null)
            return;

        Reservation reservation = null;

        try {
            if (available > 0) {
                // Direct availability is positive: attempt DIRECT booking only.
                // Do not offer segment booking if this direct attempt fails.
                reservation = manager.bookDirectReservation(
                        passenger, source, destination, selectedType);

                if (reservation == null) {
                    UITheme.warn(parentDialog, "Direct Booking Failed",
                            "Direct booking could not be completed. "
                            + "No segment-based booking was attempted.");
                    return;
                }
            } else {
                // Direct availability is zero: ask before attempting segment booking.
                boolean tryIt = UITheme.confirm(parentDialog, "Try Segment-Based Booking?",
                        "No seat is available for the entire journey in "
                        + TicketDialog.coachTypeName(selectedType)
                        + ".\n\nWould you like to try segment-based booking using this coach type?\n"
                        + "Your seat may change part-way through the journey.",
                        "Yes, try segments", "No, cancel", false);

                // No: exit without creating a reservation.
                if (!tryIt)
                    return;

                // Yes: attempt segment-based booking using the selected coach type.
                reservation = manager.bookSegmentBasedReservation(
                        passenger, source, destination, selectedType);
            }

            if (reservation != null) {
                // Persist reservation and all allocations atomically before showing the ticket.
                try {
                    new ReservationDAO().addReservation(reservation);
                } catch (java.sql.SQLException persistenceError) {
                    // Roll the in-memory booking back completely (seats released, nothing left behind).
                    try { manager.discardReservation(reservation); } catch (RuntimeException ignored) { }
                    UITheme.error(parentDialog, "Database Error",
                            "Booking could not be saved to SQLite. No ticket was issued.\n"
                            + persistenceError.getMessage());
                    return;
                }
                // Generate and display a ticket after successful booking.
                TicketDialog.show(parentDialog, reservation);

                // Refresh direct-availability counts in the open window.
                refreshAvailabilityTable(table, manager, source, destination, coachTypes);
            } else {
                // Segment-based booking was attempted but no arrangement was found.
                UITheme.warn(parentDialog, "Booking Unsuccessful",
                        "No segment-based booking arrangement was found for the selected coach type.");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.warn(parentDialog, "Booking Error", ex.getMessage());
        }
    }

    private Passenger choosePassenger(Component parent) {
        List<Passenger> passengers = RailEaseData.getPassengers();

        if (passengers == null || passengers.isEmpty()) {
            UITheme.warn(parent, "No Passengers",
                    "No registered passengers found. Please add a passenger "
                    + "in Passenger Management before booking.");
            return null;
        }

        JComboBox<Passenger> passengerBox =
                new JComboBox<>(passengers.toArray(new Passenger[0]));
        UITheme.styleCombo(passengerBox, UITheme::passengerLabel, null);
        passengerBox.setPreferredSize(new Dimension(340, 40));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(UITheme.labeled("Who is travelling?", passengerBox), BorderLayout.CENTER);

        int result = JOptionPane.showOptionDialog(
                parent, panel, "Select Passenger",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[] {"Continue", "Cancel"}, "Continue");

        if (result != 0)
            return null;

        return (Passenger) passengerBox.getSelectedItem();
    }

    private void refreshAvailabilityTable(JTable table, ReservationManager manager,
                                          Station source, Station destination,
                                          List<Coach.CoachType> coachTypes) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        for (int row = 0; row < model.getRowCount() && row < coachTypes.size(); row++) {
            model.setValueAt(
                    manager.getDirectAvailabilityCount(source, destination, coachTypes.get(row)),
                    row, 2);
        }
        table.repaint();
    }

    /*
     * Obtain or create the stable reservation manager for this train.
     * Keep this manager instance so its seat allocations remain available
     * between successive View operations.
     */
    private static synchronized ReservationManager getReservationManager(Train train) {
        ReservationManager manager = RESERVATION_MANAGERS.get(train);
        if (manager == null) {
            manager = new ReservationManager(new SeatAllocationManager(train));
            try {
                List<Reservation> persisted = new ReservationDAO().getReservationsForTrain(train);
                new SeatAllocationDAO().loadAllocationsIntoManager(train, persisted, manager.getAllocationManager());
                for (Reservation reservation : persisted) manager.restorePersistedReservation(reservation);
            } catch (java.sql.SQLException ex) {
                throw new IllegalStateException("Could not restore reservations from SQLite: " + ex.getMessage(), ex);
            }
            RESERVATION_MANAGERS.put(train, manager);
        }
        return manager;
    }

    /**
     * Returns the existing reservation managers used by this panel.
     * ReservationPanel must use these same instances so booking history and
     * cancellations remain synchronized with seat allocations.
     */
    public List<ReservationManager> getReservationManagers() {
        synchronized (TrainSearchPanel.class) {
            return new ArrayList<>(RESERVATION_MANAGERS.values());
        }
    }

    // REFRESH STATION DROPDOWNS AND TRAIN DATA
    public void refreshStations() {
        Station selectedSource = (Station) sourceComboBox.getSelectedItem();
        Station selectedDestination =
                (Station) destinationComboBox.getSelectedItem();

        sourceComboBox.removeAllItems();
        destinationComboBox.removeAllItems();

        for (Station station : RailEaseData.getStations()) {
            sourceComboBox.addItem(station);
            destinationComboBox.addItem(station);
        }

        if (selectedSource != null)
            sourceComboBox.setSelectedItem(selectedSource);
        if (selectedDestination != null)
            destinationComboBox.setSelectedItem(selectedDestination);
        else if (destinationComboBox.getItemCount() > 1)
            destinationComboBox.setSelectedIndex(1);   // do not start with source == destination

        refreshTrains();
    }

    // SYNCHRONIZE SEARCH MANAGER WITH REGISTERED TRAINS
    private void refreshTrains() {
        trainSearchManager.clearTrains();
        for (Train train : RailEaseData.getTrains()) {
            trainSearchManager.addTrain(train);
            // Build shared managers at startup so the Reservations screen can show history immediately.
            getReservationManager(train);
        }
    }

    // COMBOBOX STYLING
    private void styleComboBox(JComboBox<Station> comboBox) {
        UITheme.styleCombo(comboBox, s -> s.getStationName() + "  (" + s.getStationCode() + ")", "No stations available");
    }
}
