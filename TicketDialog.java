import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Boarding-pass style reservation ticket, shared by Train Search (after booking) and
 * Reservations (view ticket). Replaces the two copies of the ticket code that used to
 * live in those panels.
 */
public final class TicketDialog {

    private TicketDialog() { }

    /** One continuous stretch of the journey spent on the same coach and seat. */
    public record Portion(Coach coach, Seat seat, Station from, Station to) { }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------
    public static void show(Component parent, Reservation reservation) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Ticket - Reservation " + reservation.getReservationID(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(UITheme.PAGE_BG);

        JScrollPane scroll = new JScrollPane(createTicket(reservation));
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.PAGE_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JButton copy = UITheme.button("Copy as Text", UITheme.Variant.SECONDARY);
        copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(toPlainText(reservation)), null));
        JButton close = UITheme.button("Close", UITheme.Variant.PRIMARY);
        close.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.setBorder(new EmptyBorder(4, 20, 18, 24));
        buttons.add(copy);
        buttons.add(close);

        dialog.add(scroll, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setSize(680, Math.min(760, 520 + 34 * portions(reservation).size()));
        dialog.setMinimumSize(new Dimension(560, 460));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(close);
        dialog.setVisible(true);
    }

    /** Builds the ticket component (also used directly by tests/screenshots). */
    public static JComponent createTicket(Reservation r) {
        Train train = r.getTrain();
        Station from = r.getSource(), to = r.getDestination();

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.PAGE_BG);
        page.setBorder(new EmptyBorder(22, 24, 12, 24));

        UITheme.Card card = new UITheme.Card(new BorderLayout(), 0);
        card.setBorder(new EmptyBorder(5, 5, 6, 5));

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        // ---- Header band
        JPanel band = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                g2.setPaint(new GradientPaint(0, 0, UITheme.NAVY_700, getWidth(), 0, UITheme.NAVY_900));
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() + 14, 14, 14));
                g2.setColor(UITheme.GOLD);
                g2.fillRect(0, getHeight() - 3, getWidth(), 3);
                g2.dispose();
            }
        };
        band.setOpaque(false);
        band.setBorder(new EmptyBorder(16, 24, 16, 24));
        band.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("RAILEASE");
        name.setFont(UITheme.heading(Font.BOLD, 20f));
        name.setForeground(UITheme.GOLD);
        JLabel sub = new JLabel("RESERVATION TICKET");
        sub.setFont(UITheme.font(Font.BOLD, 11f));
        sub.setForeground(new Color(0xB9, 0xC6, 0xDD));
        brand.add(name);
        brand.add(sub);

        Color[] sc = UITheme.badgeColors(r.getReservationStatus().name());
        JLabel status = UITheme.badge(r.getReservationStatus().name(), sc[0], sc[1]);
        JLabel id = new JLabel("No. " + r.getReservationID());
        id.setFont(UITheme.font(Font.BOLD, 13f));
        id.setForeground(Color.WHITE);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        right.setOpaque(false);
        right.add(id);
        right.add(status);

        band.add(brand, BorderLayout.WEST);
        band.add(right, BorderLayout.EAST);
        body.add(band);

        // ---- Journey
        JPanel journey = new JPanel(new BorderLayout(14, 0));
        journey.setOpaque(false);
        journey.setBorder(new EmptyBorder(24, 28, 20, 28));
        journey.setAlignmentX(Component.LEFT_ALIGNMENT);
        journey.add(stationBlock(from, clock(train, from), "DEPARTS", SwingConstants.LEFT), BorderLayout.WEST);
        journey.add(trackLine(train), BorderLayout.CENTER);
        journey.add(stationBlock(to, clock(train, to), "ARRIVES", SwingConstants.RIGHT), BorderLayout.EAST);
        body.add(journey);

        // ---- Tear line
        body.add(tearLine());

        // ---- Details
        JPanel details = new JPanel(new GridLayout(2, 3, 18, 16));
        details.setOpaque(false);
        details.setBorder(new EmptyBorder(20, 28, 8, 28));
        details.setAlignmentX(Component.LEFT_ALIGNMENT);
        Passenger p = r.getPassenger();
        details.add(detail("Passenger", p.getPassengerName()));
        details.add(detail("Age / Gender", p.getAge() + "  /  " + title(p.getGender().name())));
        details.add(detail("Mobile", p.getMobileNumber()));
        details.add(detail("Train", train.getTrainNumber()));
        details.add(detail("Train Name", train.getTrainName()));
        details.add(detail("Distance", distance(train, from, to)));
        body.add(details);

        // ---- Seats
        JPanel seats = new JPanel();
        seats.setOpaque(false);
        seats.setLayout(new BoxLayout(seats, BoxLayout.Y_AXIS));
        seats.setBorder(new EmptyBorder(14, 28, 16, 28));
        seats.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel seatTitle = new JLabel("SEAT ASSIGNMENT");
        seatTitle.setFont(UITheme.font(Font.BOLD, 11f));
        seatTitle.setForeground(UITheme.TEXT_MUTED);
        seatTitle.setBorder(new EmptyBorder(0, 0, 8, 0));
        seats.add(seatTitle);

        List<Portion> portions = portions(r);
        if (portions.isEmpty()) {
            JLabel none = new JLabel("No active seat allocations are recorded for this reservation.");
            none.setFont(UITheme.font(Font.ITALIC, 13f));
            none.setForeground(UITheme.TEXT_FAINT);
            seats.add(none);
        }
        for (Portion portion : portions) seats.add(seatRow(portion));
        body.add(seats);

        // ---- Footer
        JLabel foot = new JLabel("Please keep this ticket for your journey.   Have a pleasant trip.", SwingConstants.CENTER);
        foot.setFont(UITheme.font(Font.ITALIC, 12f));
        foot.setForeground(UITheme.TEXT_MUTED);
        foot.setBorder(new EmptyBorder(4, 0, 18, 0));
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        foot.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        body.add(foot);

        card.add(body, BorderLayout.CENTER);
        page.add(card, BorderLayout.NORTH);
        return page;
    }

    /** Plain-text version of the ticket (used by "Copy as Text"). */
    public static String toPlainText(Reservation r) {
        Train train = r.getTrain();
        StringBuilder t = new StringBuilder();
        t.append("RAILEASE - RESERVATION TICKET\n");
        t.append("========================================\n");
        t.append("Reservation ID : ").append(r.getReservationID()).append('\n');
        t.append("Status         : ").append(r.getReservationStatus()).append('\n');
        t.append("Passenger      : ").append(r.getPassenger().getPassengerName()).append(", ")
                .append(r.getPassenger().getAge()).append(", ").append(r.getPassenger().getGender())
                .append(", ").append(r.getPassenger().getMobileNumber()).append('\n');
        t.append("Train          : ").append(train.getTrainNumber()).append(" - ").append(train.getTrainName()).append('\n');
        t.append("Journey        : ").append(r.getSource().getStationName()).append(" (").append(clock(train, r.getSource()))
                .append(") -> ").append(r.getDestination().getStationName()).append(" (")
                .append(clock(train, r.getDestination())).append(")\n");
        t.append("----------------------------------------\n");
        t.append("Seat assignment(s):\n");
        List<Portion> portions = portions(r);
        if (portions.isEmpty()) t.append("No active seat allocations are recorded.\n");
        for (Portion p : portions) {
            t.append("Coach ").append(p.coach().getCoachNumber()).append(" (").append(coachTypeName(p.coach().getCoachType()))
                    .append(") | Seat ").append(p.seat().getSeatNumber()).append(" | ")
                    .append(p.from().getStationName()).append(" -> ").append(p.to().getStationName()).append('\n');
        }
        t.append("========================================\n");
        t.append("Please keep this ticket for your journey.");
        return t.toString();
    }

    // ------------------------------------------------------------------
    // Shared helpers (also used by the panels)
    // ------------------------------------------------------------------
    /**
     * Sorts a reservation's allocations in route order and merges consecutive segments that
     * use the same coach and seat. A direct booking therefore yields one portion; a
     * segment-based booking yields one portion per continuous stretch on the same seat.
     */
    public static List<Portion> portions(Reservation r) {
        Train train = r.getTrain();
        List<SeatAllocation> allocations = new ArrayList<>(r.getAllocations());
        allocations.sort(Comparator.comparingDouble(a -> train.getRoute().getDistance(a.getSegment().getFromStation())));

        List<Portion> result = new ArrayList<>();
        if (allocations.isEmpty()) return result;

        Coach coach = allocations.get(0).getCoach();
        Seat seat = allocations.get(0).getSeat();
        Station start = allocations.get(0).getSegment().getFromStation();
        Station end = allocations.get(0).getSegment().getToStation();

        for (int i = 1; i < allocations.size(); i++) {
            SeatAllocation next = allocations.get(i);
            boolean sameSeat = next.getCoach() == coach && next.getSeat() == seat;
            boolean consecutive = next.getSegment().getFromStation() == end;
            if (sameSeat && consecutive) {
                end = next.getSegment().getToStation();
            } else {
                result.add(new Portion(coach, seat, start, end));
                coach = next.getCoach();
                seat = next.getSeat();
                start = next.getSegment().getFromStation();
                end = next.getSegment().getToStation();
            }
        }
        result.add(new Portion(coach, seat, start, end));
        return result;
    }

    /** Clock time at which the train is at {@code station}, e.g. "13:40" or "01:10 (+1d)". */
    public static String clock(Train train, Station station) {
        Duration travel = train.getTravelDuration(station);
        long total = train.getDepartureTime().toSecondOfDay() + travel.getSeconds();
        long days = total / 86_400;
        String time = LocalTime.ofSecondOfDay(total % 86_400).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        return days > 0 ? time + " (+" + days + "d)" : time;
    }

    /** "AC_3_TIER" -> "AC 3 Tier", "CHAIR_CAR" -> "Chair Car". */
    public static String coachTypeName(Coach.CoachType type) {
        StringBuilder out = new StringBuilder();
        for (String word : type.name().split("_")) {
            if (out.length() > 0) out.append(' ');
            if (word.equals("AC")) out.append("AC");
            else out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase());
        }
        return out.toString();
    }

    private static String title(String s) { return s.charAt(0) + s.substring(1).toLowerCase(); }

    private static String distance(Train train, Station from, Station to) {
        double km = train.getRoute().getDistance(to) - train.getRoute().getDistance(from);
        return (km == Math.rint(km) ? String.valueOf((long) km) : String.format("%.1f", km)) + " km";
    }

    // ------------------------------------------------------------------
    // Ticket building blocks
    // ------------------------------------------------------------------
    private static JComponent stationBlock(Station s, String time, String caption, int align) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        float x = align == SwingConstants.LEFT ? Component.LEFT_ALIGNMENT : Component.RIGHT_ALIGNMENT;

        JLabel cap = new JLabel(caption + "  " + time, align);
        cap.setFont(UITheme.font(Font.BOLD, 11f));
        cap.setForeground(UITheme.GOLD_DARK);
        JLabel name = new JLabel(s.getStationName(), align);
        name.setFont(UITheme.heading(Font.BOLD, 22f));
        name.setForeground(UITheme.NAVY_900);
        JLabel code = new JLabel(s.getStationCode(), align);
        code.setFont(UITheme.font(Font.BOLD, 12f));
        code.setForeground(UITheme.TEXT_MUTED);

        for (JLabel l : new JLabel[] {cap, name, code}) { l.setAlignmentX(x); p.add(l); }
        p.add(Box.createVerticalStrut(0));
        return p;
    }

    private static JComponent trackLine(Train train) {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                int y = getHeight() / 2 + 6;
                g2.setColor(UITheme.GOLD);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {2f, 7f}, 0));
                g2.drawLine(12, y, getWidth() - 12, y);
                g2.setStroke(new BasicStroke(1f));
                g2.fill(new Ellipse2D.Double(4, y - 5, 10, 10));
                g2.fill(new Ellipse2D.Double(getWidth() - 14, y - 5, 10, 10));
                g2.setColor(UITheme.NAVY_700);
                UITheme.icon(UITheme.Glyph.TRAIN, 26, UITheme.NAVY_700)
                        .paintIcon(this, g2, getWidth() / 2 - 13, y - 30);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(120, 60));
        return c;
    }

    private static JComponent tearLine() {
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                int y = getHeight() / 2;
                g2.setColor(UITheme.BORDER_STRONG);
                g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[] {6f, 5f}, 0));
                g2.drawLine(18, y, getWidth() - 18, y);
                g2.setColor(UITheme.PAGE_BG);
                g2.fill(new Ellipse2D.Double(-9, y - 9, 18, 18));
                g2.fill(new Ellipse2D.Double(getWidth() - 9, y - 9, 18, 18));
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(100, 20));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent detail(String label, String value) {
        JPanel p = new JPanel(new BorderLayout(0, 3));
        p.setOpaque(false);
        JLabel l = new JLabel(label.toUpperCase());
        l.setFont(UITheme.font(Font.BOLD, 10f));
        l.setForeground(UITheme.TEXT_MUTED);
        JLabel v = new JLabel(value);
        v.setFont(UITheme.font(Font.BOLD, 14f));
        v.setForeground(UITheme.TEXT);
        p.add(l, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private static JComponent seatRow(Portion p) {
        JPanel row = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                UITheme.antialias(g2);
                g2.setColor(UITheme.GOLD_SOFT);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
                g2.setColor(UITheme.GOLD);
                g2.fillRect(0, 6, 3, getHeight() - 12);
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(10, 16, 10, 16));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JLabel seat = new JLabel("Coach " + p.coach().getCoachNumber() + "  \u00B7  Seat " + p.seat().getSeatNumber());
        seat.setFont(UITheme.font(Font.BOLD, 14f));
        seat.setForeground(UITheme.NAVY_900);
        JLabel type = new JLabel(coachTypeName(p.coach().getCoachType()));
        type.setFont(UITheme.font(Font.PLAIN, 12f));
        type.setForeground(UITheme.TEXT_MUTED);
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        left.add(seat);
        left.add(type);

        JLabel trip = new JLabel(p.from().getStationName() + "  \u2192  " + p.to().getStationName());
        trip.setFont(UITheme.font(Font.BOLD, 13f));
        trip.setForeground(UITheme.NAVY_700);
        trip.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(left, BorderLayout.WEST);
        row.add(trip, BorderLayout.CENTER);
        JPanel wrap = new JPanel();
        wrap.setOpaque(false);
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrap.add(row);
        wrap.add(Box.createVerticalStrut(8));
        return wrap;
    }
}
