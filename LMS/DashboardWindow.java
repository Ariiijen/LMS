import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class DashboardWindow extends JFrame {
    private User user;
    private boolean darkMode = false;
    private JTabbedPane tabs;
    private final java.util.Set<String> alertedIssues = new java.util.HashSet<>();
    private javax.swing.Timer overdueTimer;
    private javax.swing.Timer refreshTimer;
    private int lastActiveCount = -1;

    public DashboardWindow(User user) {
        this.user = user;
        setTitle("Library Dashboard - " + user.getName());
        setSize(1200, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout(12, 12));
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel welcome = new JLabel("Welcome, " + user.getName() + " ");
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton theme = new JButton("🌙 Dark Mode");
        theme.addActionListener(e -> {
            darkMode = !darkMode;
            theme.setText(darkMode ? "☀️ Light Mode" : "🌙 Dark Mode");
            applyTheme();
        });
        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> {
            dispose();
            new LoginWindow();
        });
        topRight.add(theme);
        topRight.add(logout);

        topBar.add(welcome, BorderLayout.WEST);
        topBar.add(topRight, BorderLayout.EAST);

        // Tabs
        tabs = new JTabbedPane();
        tabs.add("Dashboard", createDashboard());
        tabs.add("All Books", createAllBooksTab());
        tabs.add("Search Books", createSearchTab());
        tabs.add("My Books", createMyBooksTab());
        tabs.add("Notifications", createNotificationsTab());

        add(topBar, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        applyTheme();
        setVisible(true);
        startOverdueWatcher();
        startRefreshWatcher();
    }

    private void startRefreshWatcher() {
        if (refreshTimer != null && refreshTimer.isRunning()) refreshTimer.stop();
        lastActiveCount = Database.getActiveIssues().size();
        refreshTimer = new javax.swing.Timer(5000, e -> {
            int cur = Database.getActiveIssues().size();
            if (cur != lastActiveCount) {
                lastActiveCount = cur;
                // Refresh dashboard, all books and my books tabs if present
                try {
                    tabs.setComponentAt(0, createDashboard());
                    tabs.setComponentAt(1, createAllBooksTab());
                    tabs.setComponentAt(3, createMyBooksTab());
                } catch (Exception ex) {
                    // ignore index issues
                }
            }
        });
        refreshTimer.setInitialDelay(0);
        refreshTimer.start();
    }

    // Normalize string for fuzzy matching: lowercased, non-alphanum removed
    private String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    private boolean matchesQuery(Book b, String query) {
        if (query == null || query.isEmpty()) return false;
        String qn = normalize(query);
        String combined = normalize(b.getId()) + " " + normalize(b.getTitle()) + " " + normalize(b.getAuthor()) + " " + normalize(b.getCategory());
        // tokenized: require all tokens present (loose AND)
        String[] tokens = qn.split("\\s+");
        for (String t : tokens) {
            if (t.isEmpty()) continue;
            if (!combined.contains(t)) return false;
        }
        return true;
    }

    private void startOverdueWatcher() {
        // Check every minute for newly overdue issues for this user
        if (overdueTimer != null && overdueTimer.isRunning()) overdueTimer.stop();
        overdueTimer = new javax.swing.Timer(60_000, e -> {
            for (Issue i : Database.getOverdueIssues()) {
                if (i.getUserId().equals(user.getId()) && !alertedIssues.contains(i.getId())) {
                    Book b = Database.findBook(i.getBookId());
                    String title = b == null ? i.getBookId() : b.getTitle();
                    alertedIssues.add(i.getId());
                    // Show popup on EDT
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(DashboardWindow.this,
                                "RETURN DUE: '" + title + "' was due on " + i.getDueDate() + ". Please return it now.",
                                "Overdue Reminder", JOptionPane.WARNING_MESSAGE);
                    });
                }
            }
        });
        // Run immediately then every interval
        overdueTimer.setInitialDelay(0);
        overdueTimer.start();
    }

    private JPanel createDashboard() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 12));
        // Total Books should reflect current book list size
        stats.add(createStatCard("Total Books", String.valueOf(Database.getBooks().size()), "📚"));
        // Borrowed: show current borrowed count (active issues size)
        stats.add(createStatCard("Borrowed", String.valueOf(Database.getActiveIssues().size()), "📤"));
        // Overdue: count of overdue issues
        stats.add(createStatCard("Overdue", String.valueOf(Database.getOverdueIssues().size()), "⏰"));
        // Members: users count
        stats.add(createStatCard("Members", String.valueOf(Database.getUsers().size()), "👥"));

        // Popular books (most borrowed)
        JPanel popular = new JPanel(new BorderLayout());
        JLabel popTitle = new JLabel("Top Borrowed Books");
        popTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));

        DefaultListModel<String> popModel = new DefaultListModel<>();
        Map<String, Integer> bookCounts = new HashMap<>();
        for (Issue i : Database.getIssues()) bookCounts.put(i.getBookId(), bookCounts.getOrDefault(i.getBookId(), 0) + 1);
        java.util.List<Map.Entry<String, Integer>> sorted = new ArrayList<>(bookCounts.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        // Build top 5 and annotate first item with overdue info if present
        boolean first = true;
        for (int idx = 0; idx < Math.min(5, sorted.size()); idx++) {
            Map.Entry<String, Integer> e = sorted.get(idx);
            Book b = Database.findBook(e.getKey());
            String title = (b == null ? e.getKey() : b.getTitle());
            String extra = "";
            if (first) {
                // check if this book has any overdue active issues
                Optional<Issue> overdue = Database.getOverdueIssues().stream().filter(i -> i.getBookId().equals(e.getKey())).findFirst();
                if (overdue.isPresent()) {
                    int daysOverdue = -overdue.get().getDaysUntilDue();
                    if (daysOverdue <= 0) daysOverdue = 1;
                    extra = " — " + daysOverdue + " days overdue";
                }
                first = false;
            }
            popModel.addElement(title + " (" + e.getValue() + " borrows)" + extra);
        }

        JList<String> popList = new JList<>(popModel);
        popular.add(popTitle, BorderLayout.NORTH);
        popular.add(new JScrollPane(popList), BorderLayout.CENTER);

        // Allow manual refresh of dashboard stats
        JPanel northWithRefresh = new JPanel(new BorderLayout());
        northWithRefresh.add(stats, BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(ae -> {
            // rebuild dashboard tab
            tabs.setComponentAt(0, createDashboard());
        });
        JPanel rpanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rpanel.add(refresh);
        northWithRefresh.add(rpanel, BorderLayout.EAST);

        p.add(northWithRefresh, BorderLayout.NORTH);
        p.add(popular, BorderLayout.CENTER);

        return p;
    }

    private JPanel createAllBooksTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Title", "Author", "Category", "Status", "Action"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return c == 5; }
        };
        JTable table = new JTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);

        // Show all books with status and action (Borrow only when available)
        for (Book b : Database.getBooks()) {
            boolean borrowed = Database.isBookBorrowed(b.getId());
            String status = borrowed ? "Borrowed" : "Available";
            String action = borrowed ? "" : "Borrow";
            model.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(), status, action});
        }

        // Click on Action column to borrow
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());
                if (col == 5 && row >= 0) {
                    String action = String.valueOf(table.getValueAt(row, 5));
                    if (!"Borrow".equalsIgnoreCase(action)) return; // nothing to do
                    String bookId = String.valueOf(table.getValueAt(row, 0));
                    if (Database.isBookBorrowed(bookId)) {
                        JOptionPane.showMessageDialog(DashboardWindow.this, "This book is no longer available.", "Not Available", JOptionPane.WARNING_MESSAGE);
                        // refresh All Books tab and dashboard
                        tabs.setComponentAt(1, createAllBooksTab());
                        tabs.setComponentAt(0, createDashboard());
                        return;
                    }
                    int confirm = JOptionPane.showConfirmDialog(DashboardWindow.this, "Borrow this book?", "Confirm Borrow", JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        // create a new issue
                        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
                        String today = fmt.format(new Date());
                        String due = fmt.format(new Date(System.currentTimeMillis() + 14L*24*60*60*1000));
                        String iid = Database.nextIssueId();
                        Issue iss = new Issue(iid, bookId, user.getId(), today, due, false, "");
                        Database.addIssue(iss);
                        JOptionPane.showMessageDialog(DashboardWindow.this, "Book borrowed successfully! Due: " + due);
                        // refresh both tabs: dashboard and all books
                        tabs.setComponentAt(1, createAllBooksTab());
                        tabs.setComponentAt(0, createDashboard());
                    }
                }
            }
        });

        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }

    private JPanel createSearchTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel searchBar = new JPanel(new BorderLayout(8, 8));
        JLabel label = new JLabel("Search by ID, Title, Author, or Category:");
        JTextField q = new JTextField();
        JButton search = new JButton("Search");

        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Title", "Author", "Category", "Status", "Action"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return c == 5; }
        };
        JTable table = new JTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(200);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);

        search.addActionListener(e -> {
            model.setRowCount(0);
            String query = q.getText().toLowerCase().trim();
            if (query.isEmpty()) {
                JOptionPane.showMessageDialog(DashboardWindow.this, "Please enter a search query", "Empty Search", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            int resultCount = 0;
            for (Book b : Database.getBooks()) {
                if (!matchesQuery(b, query)) continue;
                String status = Database.isBookBorrowed(b.getId()) ? "Borrowed" : "Available";
                if (Database.isBookBorrowed(b.getId())) {
                    // show borrowed rows without action
                    model.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(), status, ""});
                } else {
                    // available -> show Borrow action
                    model.addRow(new Object[]{b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(), status, "Borrow"});
                }
                resultCount++;
            }
            if (resultCount == 0) {
                JOptionPane.showMessageDialog(DashboardWindow.this, "No books found matching '" + query + "'", "Search Results", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        q.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER) search.doClick(); }
        });

        // Click on Action column to borrow from search results
        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());
                if (col == 5 && row >= 0) {
                    String bookId = String.valueOf(table.getValueAt(row, 0));
                    if (Database.isBookBorrowed(bookId)) {
                        JOptionPane.showMessageDialog(DashboardWindow.this, "This book is no longer available.", "Not Available", JOptionPane.WARNING_MESSAGE);
                        tabs.setComponentAt(1, createAllBooksTab());
                        tabs.setComponentAt(0, createDashboard());
                        return;
                    }
                    int confirm = JOptionPane.showConfirmDialog(DashboardWindow.this, "Borrow this book?", "Confirm Borrow", JOptionPane.YES_NO_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
                        String today = fmt.format(new Date());
                        String due = fmt.format(new Date(System.currentTimeMillis() + 14L*24*60*60*1000));
                        String iid = Database.nextIssueId();
                        Issue iss = new Issue(iid, bookId, user.getId(), today, due, false, "");
                        Database.addIssue(iss);
                        JOptionPane.showMessageDialog(DashboardWindow.this, "Book borrowed successfully! Due: " + due);
                        tabs.setComponentAt(1, createAllBooksTab());
                        tabs.setComponentAt(0, createDashboard());
                        // refresh search results
                        search.doClick();
                    }
                }
            }
        });

        searchBar.add(label, BorderLayout.WEST);
        JPanel centerSearch = new JPanel(new BorderLayout(8, 0));
        centerSearch.add(q, BorderLayout.CENTER);
        centerSearch.add(search, BorderLayout.EAST);
        searchBar.add(centerSearch, BorderLayout.CENTER);

        p.add(searchBar, BorderLayout.NORTH);
        p.add(new JScrollPane(table), BorderLayout.CENTER);

        return p;
    }

    private JPanel createMyBooksTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        DefaultTableModel model = new DefaultTableModel(new String[]{"Book Title", "Issue Date", "Due Date", "Status", "Action"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return c == 4; }
        };
        JTable table = new JTable(model);

        for (Issue i : Database.getIssuesByUser(user.getId())) {
            if (!i.isReturned()) {
                Book b = Database.findBook(i.getBookId());
                String title = b == null ? i.getBookId() : b.getTitle();
                String status = i.isOverdue() ? "OVERDUE" : "Due in " + i.getDaysUntilDue() + " days";
                model.addRow(new Object[]{title, i.getIssueDate(), i.getDueDate(), status, "Return"});
            }
        }

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                int row = table.rowAtPoint(e.getPoint());
                if (col == 4) {
                    java.util.List<Issue> userIssues = Database.getIssuesByUser(user.getId());
                    Issue selected = userIssues.stream().filter(i -> !i.isReturned()).skip(row).findFirst().orElse(null);
                    if (selected != null) {
                        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
                        Database.returnIssue(selected.getId(), fmt.format(new Date()));
                        model.removeRow(row);
                        JOptionPane.showMessageDialog(DashboardWindow.this, "Book returned successfully!");
                    }
                }
            }
        });

        p.add(new JScrollPane(table), BorderLayout.CENTER);

        return p;
    }

    private JPanel createNotificationsTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        DefaultListModel<String> model = new DefaultListModel<>();

        // Overdue notifications
        for (Issue i : Database.getOverdueIssues()) {
            if (i.getUserId().equals(user.getId())) {
                Book b = Database.findBook(i.getBookId());
                String title = b == null ? i.getBookId() : b.getTitle();
                model.addElement("🔴 OVERDUE: " + title + " - Due: " + i.getDueDate());
            }
        }

        // Upcoming due notifications (within 3 days)
        for (Issue i : Database.getUpcomingDue()) {
            if (i.getUserId().equals(user.getId())) {
                Book b = Database.findBook(i.getBookId());
                String title = b == null ? i.getBookId() : b.getTitle();
                model.addElement("🟡 UPCOMING: " + title + " - Due: " + i.getDueDate() + " (" + i.getDaysUntilDue() + " days)");
            }
        }

        if (model.size() == 0) {
            model.addElement("✅ No notifications - All books are on track!");
        }

        JList<String> list = new JList<>(model);
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        p.add(new JScrollPane(list), BorderLayout.CENTER);

        return p;
    }

    private JPanel createStatCard(String title, String value, String icon) {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        p.setBackground(new Color(255, 255, 255));

        JLabel ic = new JLabel(icon);
        ic.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        t.setForeground(new Color(100, 100, 100));

        JPanel text = new JPanel(new BorderLayout());
        text.setOpaque(false);
        text.add(v, BorderLayout.CENTER);
        text.add(t, BorderLayout.SOUTH);

        p.add(ic, BorderLayout.WEST);
        p.add(text, BorderLayout.CENTER);

        return p;
    }

    private void applyTheme() {
        Color bg = darkMode ? new Color(30, 30, 35) : new Color(250, 250, 250);
        Color fg = darkMode ? Color.WHITE : Color.DARK_GRAY;
        getContentPane().setBackground(bg);
        updateComponentTheme(getContentPane(), bg, fg);
        repaint();
    }

    private void updateComponentTheme(Component c, Color bg, Color fg) {
        if (c instanceof JComponent) ((JComponent) c).setOpaque(true);
        c.setBackground(bg);
        c.setForeground(fg);
        if (c instanceof Container) {
            for (Component ch : ((Container) c).getComponents()) updateComponentTheme(ch, bg, fg);
        }
    }
}
