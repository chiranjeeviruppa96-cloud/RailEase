import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RailEaseGUI extends JFrame {

    private static final int SIDEBAR_WIDTH = 258;

    private JPanel mainPanel;
    private CardLayout cardLayout;
    private JLabel pageTitleLabel;
    private JLabel databaseStatusLabel;
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    // References to screens
    private DashboardPanel dashboardPanel;
    private StationManagementPanel stationManagementPanel;
    private RouteManagementPanel routeManagementPanel;
    private TrainManagementPanel trainManagementPanel;
    private CoachManagementPanel coachManagementPanel;
    private PassengerManagementPanel passengerManagementPanel;
    private TrainSearchPanel trainSearchPanel;
    private ReservationPanel reservationPanel;

    public RailEaseGUI() {

        UITheme.install();

        // Database schema must exist and persistent data must be loaded before panels are built.
        try {
            DatabaseInitializer.initializeDatabase();
            RailEaseData.loadFromDatabase();
        } catch (Exception ex) {
            UITheme.error(null, "Database Startup Error",
                    "RailEase could not load its database.\n" + ex.getMessage()
                    + "\n\nCheck data/railease.db and the SQLite JDBC library.");
            throw new IllegalStateException("Could not initialize RailEase persistence.", ex);
        }

        // Main window configuration
        setTitle("RailEase - Seamless Railway Reservation System");
        setIconImage(UITheme.appIcon(64));
        setSize(1320, 820);
        setMinimumSize(new Dimension(1120, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setContentPane(buildRoot());

        // Display dashboard initially
        navigateTo("Dashboard");

        setVisible(true);
    }

    /** Builds the whole window content. Kept separate from the constructor so it can be rendered on its own. */
    private JComponent buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.PAGE_BG);

        root.add(createSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(UITheme.PAGE_BG);
        right.add(createTopBar(), BorderLayout.NORTH);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.setBackground(UITheme.PAGE_BG);

        // Create and register screens
        dashboardPanel = new DashboardPanel();
        mainPanel.add(dashboardPanel, "Dashboard");

        stationManagementPanel = new StationManagementPanel();
        mainPanel.add(stationManagementPanel, "Manage Stations");

        routeManagementPanel = new RouteManagementPanel();
        mainPanel.add(routeManagementPanel, "Manage Routes");

        trainManagementPanel = new TrainManagementPanel();
        mainPanel.add(trainManagementPanel, "Manage Trains");

        coachManagementPanel = new CoachManagementPanel();
        mainPanel.add(coachManagementPanel, "Manage Coaches");

        passengerManagementPanel = new PassengerManagementPanel();
        mainPanel.add(passengerManagementPanel, "Passengers");

        trainSearchPanel = new TrainSearchPanel();
        mainPanel.add(trainSearchPanel, "Train Search");

        // Reservations screen: reuse the reservation managers from Train Search.
        reservationPanel = new ReservationPanel(trainSearchPanel::getReservationManagers);
        mainPanel.add(reservationPanel, "Reservations");

        right.add(mainPanel, BorderLayout.CENTER);
        root.add(right, BorderLayout.CENTER);
        return root;
    }

    // ------------------------------------------------------------------
    // Top bar
    // ------------------------------------------------------------------
    private JComponent createTopBar() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(UITheme.SURFACE);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(UITheme.BORDER);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(0, 32, 0, 32));
        bar.setPreferredSize(new Dimension(100, 62));

        JLabel root = new JLabel("RailEase");
        root.setFont(UITheme.font(Font.PLAIN, 13f));
        root.setForeground(UITheme.TEXT_FAINT);
        JLabel slash = new JLabel("  /  ");
        slash.setFont(UITheme.font(Font.PLAIN, 13f));
        slash.setForeground(UITheme.BORDER_STRONG);
        pageTitleLabel = new JLabel("Dashboard");
        pageTitleLabel.setFont(UITheme.font(Font.BOLD, 14f));
        pageTitleLabel.setForeground(UITheme.NAVY_900);

        JPanel crumbs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        crumbs.setOpaque(false);
        crumbs.add(root);
        crumbs.add(slash);
        crumbs.add(pageTitleLabel);
        JPanel crumbWrap = new JPanel(new GridBagLayout());
        crumbWrap.setOpaque(false);
        crumbWrap.add(crumbs);

        JLabel date = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")));
        date.setFont(UITheme.font(Font.PLAIN, 13f));
        date.setForeground(UITheme.TEXT_MUTED);

        databaseStatusLabel = UITheme.badge("\u25CF  Database connected", UITheme.SUCCESS, UITheme.SUCCESS_BG);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        right.add(date);
        right.add(databaseStatusLabel);
        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(right);

        bar.add(crumbWrap, BorderLayout.WEST);
        bar.add(rightWrap, BorderLayout.EAST);
        return bar;
    }

    private void refreshDatabaseStatus() {
        boolean ok;
        try {
            DatabaseManager.getConnection().close();
            ok = true;
        } catch (java.sql.SQLException e) {
            ok = false;
        }
        databaseStatusLabel.setText(ok ? "\u25CF  Database connected" : "\u25CF  Database unavailable");
        databaseStatusLabel.setForeground(ok ? UITheme.SUCCESS : UITheme.DANGER);
        databaseStatusLabel.setBackground(ok ? UITheme.SUCCESS_BG : UITheme.DANGER_BG);
        databaseStatusLabel.repaint();
    }

    // ------------------------------------------------------------------
    // Sidebar
    // ------------------------------------------------------------------
    private JComponent createSidebar() {

        JPanel sidebar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, UITheme.NAVY_800, 0, getHeight(), UITheme.NAVY_950));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 18));
                g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
                g2.dispose();
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(0, 14, 16, 14));

        sidebar.add(createBrand());

        addSection(sidebar, "OVERVIEW");
        addNavigationButton(sidebar, "Dashboard", "Dashboard", UITheme.Glyph.DASHBOARD);

        addSection(sidebar, "BOOKING");
        addNavigationButton(sidebar, "Train Search", "Train Search", UITheme.Glyph.SEARCH);
        addNavigationButton(sidebar, "Reservations", "Reservations", UITheme.Glyph.TICKET);
        addNavigationButton(sidebar, "Passengers", "Passengers", UITheme.Glyph.USERS);

        addSection(sidebar, "ADMINISTRATION");
        addNavigationButton(sidebar, "Manage Trains", "Manage Trains", UITheme.Glyph.TRAIN);
        addNavigationButton(sidebar, "Manage Routes", "Manage Routes", UITheme.Glyph.ROUTE);
        addNavigationButton(sidebar, "Manage Stations", "Manage Stations", UITheme.Glyph.STATION);
        addNavigationButton(sidebar, "Manage Coaches", "Manage Coaches", UITheme.Glyph.COACH);

        sidebar.add(Box.createVerticalGlue());

        JLabel footer = new JLabel("RailEase  \u00B7  Segment Booking Engine");
        footer.setFont(UITheme.font(Font.PLAIN, 11f));
        footer.setForeground(new Color(0x7F, 0x93, 0xB5));
        footer.setBorder(new EmptyBorder(0, 10, 0, 0));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(footer);

        return sidebar;
    }

    private JComponent createBrand() {
        JPanel brand = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                UITheme.paintLogoMark(g2, 10, (getHeight() - 44) / 2, 44);
                g2.setColor(new Color(255, 255, 255, 22));
                g2.fillRect(10, getHeight() - 1, getWidth() - 20, 1);
                g2.dispose();
            }
        };
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(0, 66, 0, 0));
        brand.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 84));
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel name = new JLabel("RailEase");
        name.setFont(UITheme.heading(Font.BOLD, 23f));
        name.setForeground(Color.WHITE);
        JLabel tag = new JLabel("SEAMLESS RESERVATION");
        tag.setFont(UITheme.font(Font.BOLD, 10f));
        tag.setForeground(UITheme.GOLD);

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 0));
        text.setOpaque(false);
        text.add(name);
        text.add(tag);
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.WEST;
        gbc.weightx = 1;
        wrap.add(text, gbc);
        brand.add(wrap, BorderLayout.CENTER);
        return brand;
    }

    private void addSection(JPanel sidebar, String title) {
        JLabel label = new JLabel(title);
        label.setFont(UITheme.font(Font.BOLD, 10f));
        label.setForeground(new Color(0x8D, 0x9F, 0xBE));
        label.setBorder(new EmptyBorder(22, 12, 8, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(label);
    }

    // Create a sidebar navigation button
    private void addNavigationButton(JPanel sidebar, String buttonText, String screenName, UITheme.Glyph glyph) {
        NavButton button = new NavButton(buttonText, glyph);
        button.addActionListener(event -> navigateTo(screenName));
        navButtons.put(screenName, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(3));
    }

    /** Custom painted navigation row: icon, label, gold marker when selected. */
    private static class NavButton extends JButton {
        private final UITheme.Glyph glyph;
        private boolean active;
        private boolean hover;

        NavButton(String text, UITheme.Glyph glyph) {
            super(text);
            this.glyph = glyph;
            setFont(UITheme.font(Font.PLAIN, 14f));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setPreferredSize(new Dimension(SIDEBAR_WIDTH - 28, 44));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
            });
        }

        @Override public void updateUI() {
            // Not styled by the shared ModernButtonUI: this control paints itself.
            setUI(new javax.swing.plaf.basic.BasicButtonUI());
        }

        void setActive(boolean active) { this.active = active; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UITheme.antialias(g2);
            int w = getWidth(), h = getHeight();
            if (active) {
                g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 34), w, 0, new Color(255, 255, 255, 8)));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
                g2.setColor(UITheme.GOLD);
                g2.fill(new RoundRectangle2D.Double(0, 10, 4, h - 20, 4, 4));
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            }
            Color fg = active ? Color.WHITE : new Color(0xC3, 0xCE, 0xE3);
            UITheme.icon(glyph, 20, active ? UITheme.GOLD : new Color(0x9F, 0xB0, 0xCF)).paintIcon(this, g2, 18, (h - 20) / 2);
            g2.setFont(active ? UITheme.font(Font.BOLD, 14f) : getFont());
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 50, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------
    // Centralized navigation and screen refresh
    private void navigateTo(String screenName) {

        try {
            switch (screenName) {

                case "Dashboard":
                    dashboardPanel.refresh(trainSearchPanel == null
                            ? new ArrayList<>() : trainSearchPanel.getReservationManagers());
                    break;

                case "Manage Stations":
                    stationManagementPanel.refreshTable();
                    break;

                case "Manage Routes":
                    routeManagementPanel.refreshStationComboBox();
                    routeManagementPanel.refreshRouteComboBox();
                    routeManagementPanel.refreshRouteTable();
                    break;

                case "Manage Trains":
                    trainManagementPanel.refreshRouteComboBox();
                    trainManagementPanel.refreshTrainTable();
                    break;

                case "Manage Coaches":
                    trainManagementPanel.refreshTrainTable();
                    coachManagementPanel.refreshTrainComboBox();
                    coachManagementPanel.refreshCoachTable();
                    break;

                case "Passengers":
                    passengerManagementPanel.refreshPassengerTable();
                    break;

                case "Train Search":
                    trainSearchPanel.refreshStations();
                    break;

                case "Reservations":
                    reservationPanel.refreshPanel();
                    break;

                default:
                    return;
            }
        } catch (RuntimeException ex) {
            UITheme.error(this, "Could not open " + screenName,
                    ex.getMessage() == null ? ex.toString() : ex.getMessage());
            return;
        }

        cardLayout.show(mainPanel, screenName);
        pageTitleLabel.setText(screenName);
        navButtons.forEach((name, button) -> button.setActive(name.equals(screenName)));
        refreshDatabaseStatus();
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------
    /** Live overview: no buttons, only information. Navigation lives in the sidebar. */
    private static class DashboardPanel extends JPanel {

        private final JLabel trainsValue = valueLabel();
        private final JLabel trainsNote = noteLabel();
        private final JLabel stationsValue = valueLabel();
        private final JLabel stationsNote = noteLabel();
        private final JLabel passengersValue = valueLabel();
        private final JLabel passengersNote = noteLabel();
        private final JLabel reservationsValue = valueLabel();
        private final JLabel reservationsNote = noteLabel();

        private final javax.swing.table.DefaultTableModel recentModel =
                UITheme.tableModel("ID", "Passenger", "Journey", "Status");
        private final JPanel networkList = new JPanel();

        DashboardPanel() {
            setLayout(new BorderLayout(0, 22));
            setBackground(UITheme.PAGE_BG);
            setBorder(new EmptyBorder(26, 32, 26, 32));

            JPanel top = new JPanel();
            top.setOpaque(false);
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            JComponent hero = new Hero();
            hero.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(hero);
            top.add(Box.createVerticalStrut(20));
            JPanel cards = new JPanel(new GridLayout(1, 4, 18, 0));
            cards.setOpaque(false);
            cards.setAlignmentX(Component.LEFT_ALIGNMENT);
            cards.add(statCard("Trains", UITheme.Glyph.TRAIN, trainsValue, trainsNote, UITheme.NAVY_700));
            cards.add(statCard("Stations", UITheme.Glyph.STATION, stationsValue, stationsNote, UITheme.GOLD_DARK));
            cards.add(statCard("Passengers", UITheme.Glyph.USERS, passengersValue, passengersNote, UITheme.SUCCESS));
            cards.add(statCard("Reservations", UITheme.Glyph.TICKET, reservationsValue, reservationsNote, UITheme.INFO));
            top.add(cards);
            add(top, BorderLayout.NORTH);

            // Lower area: recent reservations + route network
            JPanel lower = new JPanel(new GridBagLayout());
            lower.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.BOTH;
            gbc.weighty = 1;

            UITheme.Card recent = new UITheme.Card(new BorderLayout(), 18);
            recent.add(UITheme.tableHeader("Recent Reservations", null), BorderLayout.NORTH);
            UITheme.ModernTable table = new UITheme.ModernTable(recentModel);
            UITheme.styleTable(table);
            table.setAutoCreateRowSorter(false);
            table.setRowSelectionAllowed(false);
            table.setEmptyMessage("No reservations have been made yet.");
            UITheme.badgeColumn(table, 3);
            UITheme.columnWidth(table, 0, 70);
            UITheme.columnWidth(table, 1, 120);
            UITheme.columnWidth(table, 2, 230);
            UITheme.columnWidth(table, 3, 125);
            recent.add(UITheme.scroll(table), BorderLayout.CENTER);

            UITheme.Card network = new UITheme.Card(new BorderLayout(), 18);
            network.add(UITheme.tableHeader("Route Network", null), BorderLayout.NORTH);
            networkList.setOpaque(false);
            networkList.setLayout(new BoxLayout(networkList, BoxLayout.Y_AXIS));
            JScrollPane networkScroll = new JScrollPane(networkList);
            networkScroll.setBorder(null);
            networkScroll.setOpaque(false);
            networkScroll.getViewport().setOpaque(false);
            network.add(networkScroll, BorderLayout.CENTER);

            gbc.gridx = 0; gbc.weightx = 0.62;
            gbc.insets = new Insets(0, 0, 0, 9);
            lower.add(recent, gbc);
            gbc.gridx = 1; gbc.weightx = 0.38;
            gbc.insets = new Insets(0, 9, 0, 0);
            lower.add(network, gbc);
            add(lower, BorderLayout.CENTER);
        }

        private static JLabel valueLabel() {
            JLabel l = new JLabel("0");
            l.setFont(UITheme.heading(Font.BOLD, 34f));
            l.setForeground(UITheme.NAVY_900);
            return l;
        }

        private static JLabel noteLabel() {
            JLabel l = new JLabel(" ");
            l.setFont(UITheme.font(Font.PLAIN, 11f));
            l.setForeground(UITheme.TEXT_MUTED);
            return l;
        }

        private static JComponent statCard(String title, UITheme.Glyph glyph, JLabel value, JLabel note, Color tint) {
            UITheme.Card card = new UITheme.Card(new BorderLayout(10, 0), 12);

            JComponent badge = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    UITheme.antialias(g2);
                    g2.setColor(UITheme.alpha(tint, 26));
                    g2.fill(new Ellipse2D.Double(0, 0, 44, 44));
                    UITheme.icon(glyph, 22, tint).paintIcon(this, g2, 11, 11);
                    g2.dispose();
                }
            };
            badge.setPreferredSize(new Dimension(44, 44));
            JPanel iconWrap = new JPanel(new GridBagLayout());
            iconWrap.setOpaque(false);
            iconWrap.add(badge);

            JLabel caption = new JLabel(title.toUpperCase());
            caption.setFont(UITheme.font(Font.BOLD, 11f));
            caption.setForeground(UITheme.TEXT_MUTED);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            caption.setAlignmentX(Component.LEFT_ALIGNMENT);
            value.setAlignmentX(Component.LEFT_ALIGNMENT);
            note.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(caption);
            text.add(value);
            text.add(note);

            card.add(iconWrap, BorderLayout.WEST);
            card.add(text, BorderLayout.CENTER);
            return card;
        }

        void refresh(List<ReservationManager> managers) {
            List<Train> trains = RailEaseData.getTrains();
            int coaches = 0, seats = 0;
            for (Train t : trains) {
                coaches += t.getCoachCount();
                for (Coach c : t.getCoaches()) seats += c.getSeatCount();
            }
            trainsValue.setText(String.valueOf(trains.size()));
            trainsNote.setText(coaches + " coaches  \u00B7  " + seats + " seats");

            stationsValue.setText(String.valueOf(RailEaseData.getStations().size()));
            stationsNote.setText(RailEaseData.getRoutes().size() + " routes defined");

            passengersValue.setText(String.valueOf(RailEaseData.getPassengers().size()));
            passengersNote.setText("registered travellers");

            List<Reservation> all = new ArrayList<>();
            for (ReservationManager m : managers) all.addAll(m.getAllReservations());
            all.sort(Comparator.comparingInt(Reservation::getReservationID).reversed());
            long confirmed = all.stream().filter(r -> r.getReservationStatus() == Reservation.ReservationStatus.CONFIRMED).count();
            long cancelled = all.stream().filter(r -> r.getReservationStatus() == Reservation.ReservationStatus.CANCELLED).count();
            reservationsValue.setText(String.valueOf(all.size()));
            reservationsNote.setText(confirmed + " booked  \u00B7  " + cancelled + " cancelled");

            recentModel.setRowCount(0);
            for (Reservation r : all.subList(0, Math.min(5, all.size()))) {
                recentModel.addRow(new Object[] {
                        r.getReservationID(),
                        r.getPassenger().getPassengerName(),
                        r.getSource().getStationName() + "  \u2192  " + r.getDestination().getStationName(),
                        r.getReservationStatus().name()
                });
            }

            networkList.removeAll();
            if (RailEaseData.getRoutes().isEmpty()) {
                JLabel none = new JLabel("No routes have been created yet.");
                none.setFont(UITheme.font(Font.PLAIN, 13f));
                none.setForeground(UITheme.TEXT_FAINT);
                networkList.add(none);
            }
            for (Route route : RailEaseData.getRoutes()) networkList.add(routeRow(route));
            networkList.revalidate();
            networkList.repaint();
        }

        private JComponent routeRow(Route route) {
            int served = 0;
            for (Train t : RailEaseData.getTrains()) if (t.getRoute().getRouteID() == route.getRouteID()) served++;

            StringBuilder chain = new StringBuilder();
            double total = 0;
            for (Map.Entry<Station, Double> e : route.getStations().entrySet()) {
                if (chain.length() > 0) chain.append("  \u2192  ");
                chain.append(e.getKey().getStationCode());
                total = e.getValue();
            }

            JPanel row = new JPanel(new BorderLayout(0, 4));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER), new EmptyBorder(12, 2, 12, 2)));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

            JLabel name = new JLabel(route.getRouteName());
            name.setFont(UITheme.font(Font.BOLD, 14f));
            name.setForeground(UITheme.NAVY_900);
            JLabel meta = new JLabel((total == Math.rint(total) ? String.valueOf((long) total) : String.valueOf(total))
                    + " km  \u00B7  " + served + (served == 1 ? " train" : " trains"));
            meta.setFont(UITheme.font(Font.PLAIN, 12f));
            meta.setForeground(UITheme.GOLD_DARK);
            JLabel stops = new JLabel(chain.length() == 0 ? "No stations yet" : chain.toString());
            stops.setFont(UITheme.font(Font.PLAIN, 12f));
            stops.setForeground(UITheme.TEXT_MUTED);

            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(name, BorderLayout.WEST);
            head.add(meta, BorderLayout.EAST);
            row.add(head, BorderLayout.NORTH);
            row.add(stops, BorderLayout.CENTER);
            return row;
        }
    }

    /** Navy welcome banner with a stylised route line. */
    private static class Hero extends JComponent {
        Hero() { setPreferredSize(new Dimension(100, 132)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 132)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            UITheme.antialias(g2);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, w, h, 18, 18);
            g2.setPaint(new GradientPaint(0, 0, UITheme.NAVY_700, w, h, UITheme.NAVY_950));
            g2.fill(shape);
            g2.setClip(shape);

            // decorative route: curved line with station dots
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fill(new Ellipse2D.Double(w - 330, -150, 380, 380));
            Path2D route = new Path2D.Double();
            route.moveTo(w - 420, h - 30);
            route.curveTo(w - 330, h - 120, w - 250, h + 10, w - 170, h - 60);
            route.curveTo(w - 120, h - 100, w - 70, h - 90, w - 24, h - 112);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {1f, 8f}, 0));
            g2.setColor(UITheme.alpha(UITheme.GOLD, 190));
            g2.draw(route);
            g2.setStroke(new BasicStroke(1f));
            double[][] stops = {{w - 420, h - 30}, {w - 290, h - 62}, {w - 170, h - 60}, {w - 24, h - 112}};
            for (double[] s : stops) {
                g2.setColor(UITheme.NAVY_950);
                g2.fill(new Ellipse2D.Double(s[0] - 8, s[1] - 8, 16, 16));
                g2.setColor(UITheme.GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(s[0] - 6, s[1] - 6, 12, 12));
            }
            g2.setClip(null);

            g2.setColor(UITheme.GOLD);
            g2.setFont(UITheme.font(Font.BOLD, 11f));
            g2.drawString("WELCOME BACK", 32, 40);
            g2.setColor(Color.WHITE);
            g2.setFont(UITheme.heading(Font.BOLD, 30f));
            g2.drawString("Welcome to RailEase", 32, 79);
            g2.setColor(new Color(0xC3, 0xCE, 0xE3));
            g2.setFont(UITheme.font(Font.PLAIN, 14f));
            g2.drawString("Manage railway journeys and reservations seamlessly.", 32, 108);
            g2.dispose();
        }
    }

    // Application entry point
    public static void main(String[] args) {

        // NOTE: do not force "awt.useSystemAAFontSettings". The value "on" switches every
        // label to plain grayscale smoothing and overrides Windows ClearType (blurry text).

        SwingUtilities.invokeLater(() -> {
            UITheme.install();
            new RailEaseGUI();
        });
    }
}
