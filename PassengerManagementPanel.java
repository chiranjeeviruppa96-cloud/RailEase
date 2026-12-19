import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class PassengerManagementPanel extends JPanel {

    private JTextField nameField;
    private JTextField ageField;
    private JTextField mobileField;

    private JComboBox<Passenger.Gender> genderComboBox;

    private DefaultTableModel tableModel;
    private UITheme.ModernTable passengerTable;
    private JLabel countBadge;

    public PassengerManagementPanel() {

        setLayout(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Passenger Management",
                "Register passengers and manage passenger information."), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(createForm(), BorderLayout.NORTH);
        content.add(createTable(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        // LOAD EXISTING PASSENGERS
        refreshPassengerTable();
    }

    // PASSENGER REGISTRATION FORM
    private JComponent createForm() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(0, 14), 20);
        card.add(UITheme.sectionTitle("Register a Passenger"), BorderLayout.NORTH);

        nameField = UITheme.field(14, "Full name");
        ageField = UITheme.field(6, "Age (1 - 120)");
        mobileField = UITheme.field(12, "10-digit mobile number");

        genderComboBox = new JComboBox<>(Passenger.Gender.values());
        UITheme.styleCombo(genderComboBox, g -> g.name().charAt(0) + g.name().substring(1).toLowerCase(), null);

        JButton clearButton = UITheme.button("Clear Form", UITheme.Variant.SECONDARY);
        JButton addButton = UITheme.button("Register Passenger", UITheme.Variant.PRIMARY);
        addButton.addActionListener(e -> registerPassenger());
        clearButton.addActionListener(e -> clearForm());
        mobileField.addActionListener(e -> registerPassenger());

        UITheme.FormGrid grid = new UITheme.FormGrid(4);
        grid.row(UITheme.labeled("Passenger Name", nameField),
                 UITheme.labeled("Age", ageField),
                 UITheme.labeled("Gender", genderComboBox),
                 UITheme.labeled("Mobile Number", mobileField));
        grid.actions(clearButton, addButton);
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    // PASSENGER TABLE
    private JComponent createTable() {

        UITheme.Card card = new UITheme.Card(new BorderLayout(), 20);

        countBadge = UITheme.badge("0 passengers", UITheme.NAVY_700, UITheme.INFO_BG);
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        trailing.setOpaque(false);
        trailing.add(countBadge);
        card.add(UITheme.tableHeader("Registered Passengers", trailing), BorderLayout.NORTH);

        tableModel = UITheme.tableModel("Passenger ID", "Passenger Name", "Age", "Gender", "Mobile Number");
        passengerTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(passengerTable);
        passengerTable.setEmptyMessage("No passengers registered yet.");
        UITheme.columnWidth(passengerTable, 0, 100);
        UITheme.columnWidth(passengerTable, 1, 260);
        UITheme.columnWidth(passengerTable, 2, 60);

        card.add(UITheme.scroll(passengerTable), BorderLayout.CENTER);
        return card;
    }

    // REGISTER A NEW PASSENGER
    private void registerPassenger() {

        try {

            String name = nameField.getText().trim();
            String ageText = ageField.getText().trim();
            String mobile = mobileField.getText().trim();

            Passenger.Gender gender =
                    (Passenger.Gender) genderComboBox.getSelectedItem();

            // CHECK EMPTY FIELDS
            if (name.isEmpty()
                    || ageText.isEmpty()
                    || mobile.isEmpty()) {

                UITheme.warn(this, "Missing Information", "Please fill in all passenger details.");
                return;
            }

            // VALIDATE AGE FORMAT
            int age;

            try {
                age = Integer.parseInt(ageText);
            } catch (NumberFormatException ex) {

                UITheme.error(this, "Invalid Age", "Age must be a valid whole number.");
                return;
            }

            // CREATE PASSENGER USING EXISTING BUSINESS CLASS
            Passenger passenger =
                    new Passenger(name, age, gender, mobile);

            // Persist first, then update the shared cache.
            new PassengerDAO().addPassenger(passenger);
            RailEaseData.addPassenger(passenger);

            // REFRESH TABLE
            refreshPassengerTable();

            // CLEAR FORM
            clearForm();

            UITheme.info(this, "Registration Successful",
                    "Passenger registered successfully!\nPassenger ID: " + passenger.getPassengerID());

        } catch (java.sql.SQLException ex) {
            UITheme.error(this, "Database Error",
                    "Could not save passenger to SQLite.\n" + UITheme.friendlyDbMessage(ex));
        } catch (IllegalArgumentException ex) {

            UITheme.error(this, "Invalid Passenger Details", ex.getMessage());
        }
    }

    // REFRESH PASSENGER TABLE
    public void refreshPassengerTable() {

        tableModel.setRowCount(0);
        for (Passenger passenger : RailEaseData.getPassengers()) {

            tableModel.addRow(new Object[] {
                    passenger.getPassengerID(),
                    passenger.getPassengerName(),
                    passenger.getAge(),
                    passenger.getGender().name().charAt(0) + passenger.getGender().name().substring(1).toLowerCase(),
                    passenger.getMobileNumber()
            });
        }

        int n = tableModel.getRowCount();
        countBadge.setText(n + (n == 1 ? " passenger" : " passengers"));
    }

    // CLEAR INPUT FIELDS
    private void clearForm() {

        nameField.setText("");
        ageField.setText("");
        mobileField.setText("");

        genderComboBox.setSelectedIndex(0);

        nameField.requestFocusInWindow();
    }
}
