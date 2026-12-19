import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * RailEase reservation screen.
 *
 * IMPORTANT:
 * Pass a supplier that returns the SAME ReservationManager instances used by
 * TrainSearchPanel. Do not create new ReservationManager objects for this panel.
 *
 * Example after TrainSearchPanel exposes getReservationManagers():
 *     new ReservationPanel(trainSearchPanel::getReservationManagers);
 */
public class ReservationPanel extends JPanel {

    private final Supplier<List<ReservationManager>> managerSupplier;

    private JComboBox<Passenger> passengerComboBox;
    private JButton viewReservationsButton;
    private JTextField searchField;
    private UITheme.ModernTable reservationTable;
    private DefaultTableModel tableModel;

    private JLabel totalValueLabel;
    private JLabel confirmedValueLabel;
    private JLabel cancelledValueLabel;
    private JLabel resultLabel;

    private Passenger selectedPassenger;
    private final List<Reservation> displayedReservations = new ArrayList<>();

    /**
     * Preferred constructor. The supplier must return the managers used by
     * TrainSearchPanel so reservations and cancellations share the same data.
     */
    public ReservationPanel(Supplier<List<ReservationManager>> managerSupplier) {
        if (managerSupplier == null) {
            throw new IllegalArgumentException(
                    "Reservation manager supplier cannot be null.");
        }

        this.managerSupplier = managerSupplier;
        initializePanel();
        refreshPassengerChoices();
    }

    /**
     * Convenience constructor for callers that already have the shared list.
     * The supplied list must contain the existing managers, not newly-created
     * ReservationManager instances.
     */
    public ReservationPanel(List<ReservationManager> reservationManagers) {
        this(() -> reservationManagers);
    }

    private void initializePanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Reservations",
                "View, search and cancel reservations made by a passenger."), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
    }

    private JPanel createMainContent() {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JComponent selection = createPassengerSelection();
        selection.setAlignmentX(Component.LEFT_ALIGNMENT);
        JComponent summary = createSummaryCards();
        summary.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(selection);
        top.add(Box.createVerticalStrut(18));
        top.add(summary);

        content.add(top, BorderLayout.NORTH);
        content.add(createReservationsArea(), BorderLayout.CENTER);
        return content;
    }

    private JPanel createSummaryCards() {
        totalValueLabel = new JLabel("0");
        confirmedValueLabel = new JLabel("0");
        cancelledValueLabel = new JLabel("0");

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.setOpaque(false);
        cards.add(createSummaryCard("Total Reservations", totalValueLabel, UITheme.NAVY_700));
        cards.add(createSummaryCard("Confirmed", confirmedValueLabel, UITheme.SUCCESS));
        cards.add(createSummaryCard("Cancelled", cancelledValueLabel, UITheme.DANGER));
        return cards;
    }

    private JPanel createSummaryCard(String heading, JLabel valueLabel, Color accent) {
        UITheme.Card card = new UITheme.Card(new BorderLayout(14, 0), 12) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                g2.setColor(accent);
                g2.fill(new java.awt.geom.RoundRectangle2D.Double(10, 14, 4, getHeight() - 28, 4, 4));
                g2.dispose();
            }
        };
        card.setBorder(new EmptyBorder(12, 28, 12, 22));

        valueLabel.setFont(UITheme.heading(Font.BOLD, 26f));
        valueLabel.setForeground(accent);

        JLabel title = new JLabel(heading.toUpperCase());
        title.setFont(UITheme.font(Font.BOLD, 11f));
        title.setForeground(UITheme.TEXT_MUTED);

        card.add(title, BorderLayout.CENTER);
        card.add(valueLabel, BorderLayout.EAST);
        return card;
    }

    private JPanel createPassengerSelection() {
        UITheme.Card card = new UITheme.Card(new GridBagLayout(), 20);

        passengerComboBox = new JComboBox<>();
        UITheme.styleCombo(passengerComboBox, UITheme::passengerLabel, "No registered passengers");

        viewReservationsButton = UITheme.button("View Reservations", UITheme.Variant.PRIMARY, UITheme.Glyph.TICKET);
        viewReservationsButton.addActionListener(event -> {
            Passenger passenger = (Passenger) passengerComboBox.getSelectedItem();
            if (passenger == null) {
                UITheme.warn(this, "No Passenger Selected",
                        "Please register and select a passenger first.");
                return;
            }
            loadPassengerReservations(passenger);
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.SOUTH;
        gbc.gridx = 0; gbc.weightx = 1; gbc.insets = new Insets(0, 0, 0, 18);
        card.add(UITheme.labeled("Select Passenger", passengerComboBox), gbc);
        JPanel buttonWrap = new JPanel(new BorderLayout());
        buttonWrap.setOpaque(false);
        buttonWrap.add(viewReservationsButton, BorderLayout.SOUTH);
        gbc.gridx = 1; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 0);
        card.add(buttonWrap, gbc);
        return card;
    }

    private JPanel createReservationsArea() {
        UITheme.Card card = new UITheme.Card(new BorderLayout(0, 0), 20);

        resultLabel = new JLabel("Select a passenger and choose View Reservations.");
        resultLabel.setFont(UITheme.font(Font.PLAIN, 13f));
        resultLabel.setForeground(UITheme.TEXT_MUTED);

        searchField = UITheme.field(20, "Search by ID, train, station or status");
        searchField.setPreferredSize(new Dimension(300, 38));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applySearchFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applySearchFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applySearchFilter(); }
        });

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 12, 0));
        JPanel left = new JPanel(new BorderLayout(0, 3));
        left.setOpaque(false);
        left.add(UITheme.sectionTitle("Reservation History"), BorderLayout.NORTH);
        left.add(resultLabel, BorderLayout.CENTER);
        header.add(left, BorderLayout.WEST);
        header.add(searchField, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        tableModel = UITheme.tableModel("Reservation ID", "Train", "Source", "Destination", "Status");
        reservationTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(reservationTable);
        reservationTable.setEmptyMessage("No reservations to show.");
        UITheme.badgeColumn(reservationTable, 4);
        UITheme.columnWidth(reservationTable, 0, 90);
        UITheme.columnWidth(reservationTable, 1, 230);
        card.add(UITheme.scroll(reservationTable), BorderLayout.CENTER);

        JButton viewTicket = UITheme.button("View Ticket", UITheme.Variant.PRIMARY, UITheme.Glyph.TICKET);
        JButton cancel = UITheme.button("Cancel Reservation", UITheme.Variant.DANGER);
        viewTicket.addActionListener(event -> viewSelectedReservation());
        cancel.addActionListener(event -> cancelSelectedReservation());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(14, 0, 0, 0));
        actions.add(viewTicket);
        actions.add(cancel);
        card.add(actions, BorderLayout.SOUTH);

        return card;
    }

    public final void refreshPassengerChoices() {
        Passenger previousSelection =
                (Passenger) (passengerComboBox == null
                        ? null : passengerComboBox.getSelectedItem());

        if (passengerComboBox == null) {
            return;
        }

        passengerComboBox.removeAllItems();
        for (Passenger passenger : RailEaseData.getPassengers()) {
            if (passenger != null) {
                passengerComboBox.addItem(passenger);
            }
        }

        if (previousSelection != null) {
            passengerComboBox.setSelectedItem(previousSelection);
        }

        if (RailEaseData.getPassengers().isEmpty()) {
            resultLabel.setText("No registered passengers are available.");
        }
    }

    /** Public refresh hook for use when navigating back to this page. */
    public void refreshPanel() {
        refreshPassengerChoices();
        if (selectedPassenger != null) {
            loadPassengerReservations(selectedPassenger);
        } else {
            clearReservationTable();
        }
    }

    private List<ReservationManager> getCurrentManagers() {
        List<ReservationManager> supplied = managerSupplier.get();
        return supplied == null
                ? new ArrayList<>()
                : new ArrayList<>(supplied);
    }

    private List<Reservation> getReservationsForPassenger(Passenger passenger) {
        List<Reservation> result = new ArrayList<>();
        if (passenger == null) {
            return result;
        }

        for (ReservationManager manager : getCurrentManagers()) {
            if (manager == null) {
                continue;
            }

            for (Reservation reservation :
                    manager.getPassengerReservations(passenger)) {
                boolean alreadyAdded = false;
                for (Reservation existing : result) {
                    if (existing.getReservationID()
                            == reservation.getReservationID()) {
                        alreadyAdded = true;
                        break;
                    }
                }
                if (!alreadyAdded) {
                    result.add(reservation);
                }
            }
        }

        result.sort(Comparator.comparingInt(Reservation::getReservationID));
        return result;
    }

    private void loadPassengerReservations(Passenger passenger) {
        selectedPassenger = passenger;
        displayedReservations.clear();
        displayedReservations.addAll(getReservationsForPassenger(passenger));

        updateSummaryCards(displayedReservations);
        applySearchFilter();

        if (displayedReservations.isEmpty()) {
            resultLabel.setText("No reservations found for "
                    + passenger.getPassengerName() + ".");
            reservationTable.setEmptyMessage(passenger.getPassengerName() + " has not made any reservations yet.");
        } else {
            resultLabel.setText(displayedReservations.size()
                    + " reservation(s) for "
                    + passenger.getPassengerName() + ".");
        }
    }

    private void updateSummaryCards(List<Reservation> reservations) {
        int confirmed = 0;
        int cancelled = 0;

        for (Reservation reservation : reservations) {
            if (reservation.getReservationStatus()
                    == Reservation.ReservationStatus.CONFIRMED) {
                confirmed++;
            } else if (reservation.getReservationStatus()
                    == Reservation.ReservationStatus.CANCELLED) {
                cancelled++;
            }
        }

        totalValueLabel.setText(String.valueOf(reservations.size()));
        confirmedValueLabel.setText(String.valueOf(confirmed));
        cancelledValueLabel.setText(String.valueOf(cancelled));
    }

    private void clearReservationTable() {
        displayedReservations.clear();
        tableModel.setRowCount(0);
        updateSummaryCards(displayedReservations);
        resultLabel.setText("Select a passenger and choose View Reservations.");
        reservationTable.setEmptyMessage("No reservations to show.");
    }

    private void applySearchFilter() {
        if (tableModel == null) {
            return;
        }

        tableModel.setRowCount(0);
        String query = searchField == null
                ? "" : searchField.getText().trim().toLowerCase();

        for (Reservation reservation : displayedReservations) {
            Train train = reservation.getTrain();
            String trainText = train.getTrainNumber() + " "
                    + train.getTrainName();
            String source = reservation.getSource().getStationName();
            String destination =
                    reservation.getDestination().getStationName();
            String status = reservation.getReservationStatus().toString();

            String searchable = (
                    reservation.getReservationID() + " "
                    + trainText + " " + source + " "
                    + destination + " " + status
            ).toLowerCase();

            if (query.isEmpty() || searchable.contains(query)) {
                tableModel.addRow(new Object[] {
                        reservation.getReservationID(),
                        trainText,
                        source,
                        destination,
                        status
                });
            }
        }

        if (!query.isEmpty()) {
            resultLabel.setText(tableModel.getRowCount()
                    + " matching reservation(s).");
            reservationTable.setEmptyMessage("No reservations match \"" + searchField.getText().trim() + "\".");
        } else if (selectedPassenger != null) {
            resultLabel.setText(displayedReservations.size()
                    + " reservation(s) for "
                    + selectedPassenger.getPassengerName() + ".");
        }
    }

    private Reservation getSelectedReservation() {
        int selectedRow = reservationTable.getSelectedRow();
        if (selectedRow < 0) {
            UITheme.warn(this, "No Reservation Selected",
                    "Please select a reservation from the table first.");
            return null;
        }

        int modelRow = reservationTable.convertRowIndexToModel(selectedRow);
        int reservationID =
                Integer.parseInt(tableModel.getValueAt(modelRow, 0).toString());

        for (Reservation reservation : displayedReservations) {
            if (reservation.getReservationID() == reservationID) {
                return reservation;
            }
        }

        UITheme.warn(this, "Reservation Not Found",
                "The selected reservation could not be found. Refresh and try again.");
        return null;
    }

    private ReservationManager findManagerForReservation(
            Reservation reservation) {
        for (ReservationManager manager : getCurrentManagers()) {
            if (manager == null) {
                continue;
            }

            Reservation found =
                    manager.findReservation(reservation.getReservationID());

            if (found == reservation) {
                return manager;
            }
        }
        return null;
    }

    private void viewSelectedReservation() {
        Reservation reservation = getSelectedReservation();
        if (reservation == null) {
            return;
        }

        TicketDialog.show(this, reservation);
    }

    private void cancelSelectedReservation() {
        Reservation reservation = getSelectedReservation();
        if (reservation == null) {
            return;
        }

        if (reservation.getReservationStatus()
                != Reservation.ReservationStatus.CONFIRMED) {
            UITheme.warn(this, "Cancellation Not Available",
                    "Only confirmed reservations can be cancelled.\n"
                            + "Current status: "
                            + reservation.getReservationStatus());
            return;
        }

        boolean confirmed = UITheme.confirm(this, "Confirm Cancellation",
                "Cancel reservation " + reservation.getReservationID()
                        + " for " + reservation.getPassenger().getPassengerName()
                        + "?\n\nThe seat allocations will be released.",
                "Yes, cancel it", "Keep reservation", true);

        if (!confirmed) {
            return;
        }

        ReservationManager manager = findManagerForReservation(reservation);
        if (manager == null) {
            UITheme.error(this, "Reservation Manager Not Found",
                    "The ReservationManager that owns this reservation was not found.\n"
                            + "No changes were made. Check that this panel uses the "
                            + "same manager instances as Train Search.");
            return;
        }

        try {
            if (!new ReservationDAO().cancelReservation(reservation.getReservationID())) {
                throw new java.sql.SQLException("Reservation record was not found in SQLite.");
            }
            manager.cancelReservation(reservation);

            UITheme.info(this, "Cancellation Successful",
                    "Reservation " + reservation.getReservationID()
                            + " has been cancelled successfully.\n"
                            + "Its seat allocations have been released.");

            loadPassengerReservations(selectedPassenger);
        } catch (java.sql.SQLException ex) {
            UITheme.error(this, "Database Error",
                    "Could not cancel reservation in SQLite.\n" + ex.getMessage());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.warn(this, "Cancellation Failed", ex.getMessage());
        }
    }
}
