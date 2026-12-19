import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CoachManagementPanel extends JPanel
{
    // A real railway coach never has hundreds of seats; this also stops a typo such as
    // "10000" from creating (and saving) ten thousand Seat objects.
    private static final int MAX_SEATS_PER_COACH = 200;

    private JComboBox<Train> trainComboBox;
    private JTextField coachNumberField;
    private JComboBox<Coach.CoachType> coachTypeComboBox;
    private JTextField seatCountField;

    private UITheme.ModernTable coachTable;
    private DefaultTableModel tableModel;
    private JLabel countBadge;

    private static int nextCoachID = 1;

    public CoachManagementPanel()
    {
        setLayout(new BorderLayout());
        setBackground(UITheme.PAGE_BG);
        setBorder(new EmptyBorder(26, 32, 26, 32));

        add(UITheme.pageHeader("Coach Management",
                "Add coaches to trains and manage their seat configurations."), BorderLayout.NORTH);

        // MAIN CONTENT
        JPanel contentPanel = new JPanel(new BorderLayout(0, 18));
        contentPanel.setOpaque(false);

        contentPanel.add(createFormPanel(), BorderLayout.NORTH);
        contentPanel.add(createTablePanel(), BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);

        refreshTrainComboBox();
        refreshCoachTable();
    }

    // CREATE COACH FORM
    private JPanel createFormPanel()
    {
        UITheme.Card card = new UITheme.Card(new BorderLayout(0, 14), 20);
        card.add(UITheme.sectionTitle("Add a Coach"), BorderLayout.NORTH);

        trainComboBox = new JComboBox<>();
        UITheme.styleCombo(trainComboBox, t -> t.getTrainNumber() + "  \u00B7  " + t.getTrainName(), "No trains available");
        coachNumberField = UITheme.field(10, "e.g. S1");
        coachTypeComboBox = new JComboBox<>(Coach.CoachType.values());
        UITheme.styleCombo(coachTypeComboBox, TicketDialog::coachTypeName, null);
        seatCountField = UITheme.field(10, "1 - " + MAX_SEATS_PER_COACH);

        JButton clearButton = UITheme.button("Clear", UITheme.Variant.SECONDARY);
        JButton addButton = UITheme.button("Add Coach", UITheme.Variant.PRIMARY);
        addButton.addActionListener(e -> addCoach());
        clearButton.addActionListener(e -> clearForm());

        UITheme.FormGrid grid = new UITheme.FormGrid(4);
        grid.row(UITheme.labeled("Select Train", trainComboBox),
                 UITheme.labeled("Coach Number", coachNumberField),
                 UITheme.labeled("Coach Type", coachTypeComboBox),
                 UITheme.labeled("Number of Seats", seatCountField));
        grid.actions(clearButton, addButton);
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    // CREATE COACH TABLE
    private JPanel createTablePanel()
    {
        UITheme.Card card = new UITheme.Card(new BorderLayout(), 20);

        countBadge = UITheme.badge("0 coaches", UITheme.NAVY_700, UITheme.INFO_BG);
        JPanel trailing = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        trailing.setOpaque(false);
        trailing.add(countBadge);
        card.add(UITheme.tableHeader("Registered Coaches", trailing), BorderLayout.NORTH);

        tableModel = UITheme.tableModel("Coach ID", "Coach No.", "Coach Type",
                "Train No.", "Train Name", "Seats");

        coachTable = new UITheme.ModernTable(tableModel);
        UITheme.styleTable(coachTable);
        coachTable.setEmptyMessage("No coaches added yet. Select a train above to add one.");
        UITheme.badgeColumn(coachTable, 2);
        UITheme.columnWidth(coachTable, 0, 70);
        UITheme.columnWidth(coachTable, 2, 130);
        UITheme.columnWidth(coachTable, 4, 200);

        card.add(UITheme.scroll(coachTable), BorderLayout.CENTER);
        return card;
    }

    // ADD COACH TO SELECTED TRAIN
    private void addCoach()
    {
        Train selectedTrain = (Train) trainComboBox.getSelectedItem();

        if (selectedTrain == null)
        {
            UITheme.warn(this, "No Train Available", "Please create a train before adding a coach.");
            return;
        }

        String coachNumber = coachNumberField.getText().trim();
        String seatCountText = seatCountField.getText().trim();

        if (coachNumber.isEmpty())
        {
            UITheme.warn(this, "Invalid Input", "Please enter a coach number.");
            coachNumberField.requestFocus();
            return;
        }

        // Friendly duplicate check (the database would also refuse it, but with a cryptic message)
        for (Coach existing : selectedTrain.getCoaches())
        {
            if (existing.getCoachNumber().equals(coachNumber))
            {
                UITheme.warn(this, "Duplicate Coach Number",
                    "Train " + selectedTrain.getTrainNumber() + " already has a coach numbered \""
                    + coachNumber + "\".");
                coachNumberField.requestFocus();
                return;
            }
        }

        int seatCount;

        try
        {
            seatCount = Integer.parseInt(seatCountText);

            if (seatCount <= 0)
            {
                UITheme.warn(this, "Invalid Seat Count", "Number of seats must be greater than zero.");
                seatCountField.requestFocus();
                return;
            }
            if (seatCount > MAX_SEATS_PER_COACH)
            {
                UITheme.warn(this, "Invalid Seat Count",
                    "A coach can have at most " + MAX_SEATS_PER_COACH + " seats.");
                seatCountField.requestFocus();
                return;
            }
        }
        catch (NumberFormatException exception)
        {
            UITheme.warn(this, "Invalid Input", "Please enter a valid whole number for the seat count.");
            seatCountField.requestFocus();
            return;
        }

        Coach.CoachType selectedType =
            (Coach.CoachType) coachTypeComboBox.getSelectedItem();

        try
        {
            // CREATE COACH USING THE EXISTING CLASS
            Coach coach = new Coach(
                nextCoachID,
                coachNumber,
                selectedType,
                seatCount
            );

            // Persist the coach and its seats before changing the in-memory train.
            new CoachDAO().addCoach(selectedTrain.getTrainID(), coach);
            selectedTrain.addCoach(coach);

            nextCoachID++;

            refreshCoachTable();
            clearForm();

            UITheme.info(this, "Coach Added",
                "Coach added successfully!\n"
                + "Coach Number: " + coach.getCoachNumber()
                + "\nCoach Type: " + TicketDialog.coachTypeName(coach.getCoachType())
                + "\nSeats Created: " + coach.getSeatCount());
        }
        catch (java.sql.SQLException exception)
        {
            UITheme.error(this, "Database Error",
                "Could not save coach and seats to SQLite.\n" + UITheme.friendlyDbMessage(exception));
        }
        catch (IllegalArgumentException exception)
        {
            UITheme.error(this, "Unable to Add Coach", exception.getMessage());
        }
    }

    // REFRESH TRAIN DROPDOWN
    public void refreshTrainComboBox()
    {
        Train previouslySelected =
            (Train) trainComboBox.getSelectedItem();

        trainComboBox.removeAllItems();

        List<Train> trains = RailEaseData.getTrains();
        int maxCoach = 0;
        for (Train t : trains) for (Coach c : t.getCoaches()) maxCoach = Math.max(maxCoach, c.getCoachID());
        nextCoachID = Math.max(nextCoachID, maxCoach + 1);
        for (Train train : trains)
        {
            trainComboBox.addItem(train);
        }

        if (previouslySelected != null)
        {
            for (int i = 0; i < trainComboBox.getItemCount(); i++)
            {
                Train train = trainComboBox.getItemAt(i);

                if (train.getTrainID() == previouslySelected.getTrainID())
                {
                    trainComboBox.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    // REFRESH COACH TABLE
    public void refreshCoachTable()
    {
        if (tableModel == null)
            return;

        tableModel.setRowCount(0);
        for (Train train : RailEaseData.getTrains())
        {
            for (Coach coach : train.getCoaches())
            {
                tableModel.addRow(new Object[] {
                    coach.getCoachID(),
                    coach.getCoachNumber(),
                    coach.getCoachType().name(),
                    train.getTrainNumber(),
                    train.getTrainName(),
                    coach.getSeatCount()
                });
            }
        }

        int n = tableModel.getRowCount();
        countBadge.setText(n + (n == 1 ? " coach" : " coaches"));
    }

    // CLEAR FORM
    private void clearForm()
    {
        coachNumberField.setText("");
        seatCountField.setText("");
        coachTypeComboBox.setSelectedIndex(0);
        coachNumberField.requestFocus();
    }
}
