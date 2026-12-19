import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class StationManagementPanel extends JPanel {

    private JTextField stationIDField;
    private JTextField stationCodeField;
    private JTextField stationNameField;
    private JComboBox<Station.StationType> stationTypeComboBox;

    private DefaultTableModel tableModel;
    private UITheme.ModernTable stationTable;
    private JLabel countBadge;

    public StationManagementPanel() {

        setLayout(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Station Management",
                "Add railway stations and view registered station details."), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);

        refreshTable();
    }

    // Main content
    private JPanel createMainContent() {

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        content.add(createStationForm(), BorderLayout.NORTH);
        content.add(createStationTable(), BorderLayout.CENTER);

        return content;
    }

    // Form for entering station details
    private JPanel createStationForm() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(0, 14), 20);
        card.add(UITheme.sectionTitle("New Station"), BorderLayout.NORTH);

        stationIDField = UITheme.field(10, "e.g. 12");
        stationCodeField = UITheme.field(10, "e.g. HYDC");
        stationNameField = UITheme.field(10, "e.g. Hyderabad");

        stationTypeComboBox = new JComboBox<>(Station.StationType.values());
        UITheme.styleCombo(stationTypeComboBox,
                type -> capitalise(type.name()) + "  (" + type.getCode() + ")", null);

        JButton clearButton = UITheme.button("Clear", UITheme.Variant.SECONDARY);
        JButton addButton = UITheme.button("Add Station", UITheme.Variant.PRIMARY);
        clearButton.addActionListener(event -> clearForm());
        addButton.addActionListener(event -> addStation());

        UITheme.FormGrid grid = new UITheme.FormGrid(4);
        grid.row(UITheme.labeled("Station ID", stationIDField),
                 UITheme.labeled("Station Code", stationCodeField),
                 UITheme.labeled("Station Name", stationNameField),
                 UITheme.labeled("Station Type", stationTypeComboBox));
        grid.actions(clearButton, addButton);

        JLabel hint = UITheme.mutedLabel("The station code must end with the letter of its type "
                + "(Central C, Junction J, Terminal T, Main M, Halt H).");

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(grid, BorderLayout.CENTER);
        center.add(hint, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);

        stationNameField.addActionListener(e -> addStation());
        return card;
    }

    private static String capitalise(String s) {
        return s.charAt(0) + s.substring(1).toLowerCase();
    }

    // Station table
    private JPanel createStationTable() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(), 20);

        countBadge = UITheme.badge("0 stations", UITheme.NAVY_700, UITheme.INFO_BG);
        JButton refreshButton = UITheme.button("Refresh", UITheme.Variant.GHOST, UITheme.Glyph.REFRESH);
        refreshButton.addActionListener(event -> refreshTable());

        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        trailing.setOpaque(false);
        trailing.add(countBadge);
        trailing.add(refreshButton);
        card.add(UITheme.tableHeader("Registered Stations", trailing), BorderLayout.NORTH);

        tableModel = UITheme.tableModel("Station ID", "Station Code", "Station Name", "Station Type");
        stationTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(stationTable);
        stationTable.setEmptyMessage("No stations registered yet. Add your first station above.");
        UITheme.badgeColumn(stationTable, 3);
        UITheme.columnWidth(stationTable, 0, 80);
        UITheme.columnWidth(stationTable, 1, 110);
        UITheme.columnWidth(stationTable, 2, 260);

        card.add(UITheme.scroll(stationTable), BorderLayout.CENTER);
        return card;
    }

    // Add a station
    private void addStation() {

        try {

            int stationID = Integer.parseInt(
                stationIDField.getText().trim()
            );

            // Codes are stored in upper case (HYDC); accept lower case input too.
            String stationCode = stationCodeField.getText().trim().toUpperCase();
            String stationName = stationNameField.getText().trim();

            Station.StationType stationType =
                (Station.StationType) stationTypeComboBox.getSelectedItem();

            if (stationID <= 0) {
                throw new IllegalArgumentException(
                    "Station ID must be positive."
                );
            }

            if (stationName.isEmpty()) {
                throw new IllegalArgumentException(
                    "Station name cannot be empty."
                );
            }

            // Check for duplicate station IDs and codes
            for (Station existingStation : RailEaseData.getStations()) {

                if (existingStation.getStationID() == stationID) {
                    throw new IllegalArgumentException(
                        "A station with this ID already exists."
                    );
                }

                if (existingStation.getStationCode().equalsIgnoreCase(
                        stationCode)) {

                    throw new IllegalArgumentException(
                        "A station with this code already exists."
                    );
                }
            }

            // Use the existing finalized Station class
            Station station = new Station(
                stationID,
                stationCode,
                stationName,
                stationType
            );

            if (!new StationDAO().addStation(station)) {
                throw new java.sql.SQLException("Station was not saved to the database.");
            }
            RailEaseData.addStation(station);

            refreshTable();
            clearForm();

            UITheme.info(this, "Station Added",
                    station.getStationName() + " (" + station.getStationCode() + ") was added successfully.");

        } catch (NumberFormatException exception) {

            UITheme.error(this, "Invalid Input", "Please enter a valid numeric Station ID.");

        } catch (java.sql.SQLException exception) {
            UITheme.error(this, "Database Error",
                    "Could not save station to SQLite.\n" + UITheme.friendlyDbMessage(exception));
        } catch (IllegalArgumentException exception) {

            UITheme.error(this, "Invalid Station Details", exception.getMessage());
        }
    }

    // Refresh the station table
    public void refreshTable() {

        tableModel.setRowCount(0);
        for (Station station : RailEaseData.getStations()) {

            tableModel.addRow(new Object[] {
                station.getStationID(),
                station.getStationCode(),
                station.getStationName(),
                station.getStationType().name()
            });
        }

        int n = tableModel.getRowCount();
        countBadge.setText(n + (n == 1 ? " station" : " stations"));
    }

    // Clear the input fields
    private void clearForm() {

        stationIDField.setText("");
        stationCodeField.setText("");
        stationNameField.setText("");

        stationTypeComboBox.setSelectedIndex(0);
        stationIDField.requestFocusInWindow();
    }
}
