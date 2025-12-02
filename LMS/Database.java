import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Database {
    private static final java.util.List<Book> books = new ArrayList<>();
    private static final java.util.List<User> users = new ArrayList<>();
    private static final java.util.List<Issue> issues = new ArrayList<>();
    private static final Path DATA_DIR = Paths.get("lms_data");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.csv");
    private static final Path BOOKS_FILE = DATA_DIR.resolve("books.csv");
    private static final Path ISSUES_FILE = DATA_DIR.resolve("issues.csv");

    public static void init() {
        try {
            if (!Files.exists(DATA_DIR)) Files.createDirectories(DATA_DIR);
            boolean booksExists = Files.exists(BOOKS_FILE);
            boolean usersExists = Files.exists(USERS_FILE);
            boolean issuesExists = Files.exists(ISSUES_FILE);

            // If none of the data files exist at all -> full seed
            if (!booksExists && !usersExists && !issuesExists) {
                seedDemo();
                save();
                return;
            }

            loadBooks();
            loadUsers();
            loadIssues();

            // If some files are missing or critical collections are empty, add missing demo data
            boolean anyMissingFile = !booksExists || !usersExists || !issuesExists;
            if (anyMissingFile || (books.isEmpty() && issues.isEmpty())) {
                seedMissingDemo();
                save();
            }

                // Do not auto-append demo books here; rely on `books.csv` provided by user.
        } catch (Exception e) {
            seedDemo();
            save();
        }
    }

    // Add demo books/issues/users only for missing pieces, preserving existing data when possible
    private static void seedMissingDemo() {
        // Add demo users only if none exist
        if (users.isEmpty()) {
            users.add(new User("U001", "Allyza", "ustp@library.com", HashUtils.hashPassword("pass123")));
            users.add(new User("U002", "IT", "ustpcdo@library.com", HashUtils.hashPassword("pass456")));
        }

        // Do not auto-add demo books here. The system will use `books.csv` supplied by the user.

        if (issues.isEmpty()) {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            String today = fmt.format(new Date());
            String dueDate = fmt.format(new Date(System.currentTimeMillis() + 14L*24*60*60*1000));
            String pastDue = fmt.format(new Date(System.currentTimeMillis() - 5L*24*60*60*1000));

            // Ensure we have at least one user to assign issues
            if (users.isEmpty()) {
                users.add(new User("U001", "Demo", "demo@library.com", HashUtils.hashPassword("demo")));
            }
            String uid1 = users.get(0).getId();
            String uid2 = users.size() > 1 ? users.get(1).getId() : uid1;

            issues.add(new Issue(nextIssueId(), "B001", uid1, today, dueDate, false, ""));
            issues.add(new Issue(nextIssueId(), "B002", uid2, today, dueDate, false, ""));
            // Add an overdue example
            issues.add(new Issue(nextIssueId(), "B003", uid1, today, pastDue, false, ""));
        }
    }

    private static void seedDemo() {
        books.clear(); users.clear(); issues.clear();
        // Do not auto-populate demo books here. Use `books.csv` provided by the user.
        // Users
        users.add(new User("U001", "Allyza", "ustp@library.com", HashUtils.hashPassword("pass123")));
        users.add(new User("U002", "IT", "ustpcdo@library.com", HashUtils.hashPassword("pass456")));
        // Demo issues - multiple borrows for popular books
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        String today = fmt.format(new Date());
        String dueDate = fmt.format(new Date(System.currentTimeMillis() + 14L*24*60*60*1000));
        String pastDue = fmt.format(new Date(System.currentTimeMillis() - 5L*24*60*60*1000));
        String past2 = fmt.format(new Date(System.currentTimeMillis() - 2L*24*60*60*1000));
        String past1 = fmt.format(new Date(System.currentTimeMillis() - 1L*24*60*60*1000));
        
        // B001 (To Kill a Mockingbird) - multiple borrows
        issues.add(new Issue("I001", "B001", "U001", today, dueDate, false, ""));
        issues.add(new Issue("I010", "B001", "U002", today, past1, true, past1));
        issues.add(new Issue("I011", "B001", "U001", past2, past1, true, past1));
        issues.add(new Issue("I012", "B001", "U002", past1, today, true, today));
        issues.add(new Issue("I013", "B001", "U001", past1, dueDate, true, dueDate));

        // B003 (The Great Gatsby) - borrows including an overdue
        issues.add(new Issue("I002", "B003", "U001", today, pastDue, false, "")); // Overdue
        issues.add(new Issue("I014", "B003", "U002", past2, past1, true, past1));
        issues.add(new Issue("I015", "B003", "U001", past1, today, true, today));
        issues.add(new Issue("I016", "B003", "U002", today, dueDate, false, ""));

        // B002 (1984) - borrows
        issues.add(new Issue("I018", "B002", "U001", today, dueDate, false, ""));
        issues.add(new Issue("I019", "B002", "U002", past2, past1, true, past1));
        issues.add(new Issue("I020", "B002", "U001", past1, today, true, today));

        // B004 (Pride and Prejudice) - borrows
        issues.add(new Issue("I021", "B004", "U002", today, dueDate, false, ""));
        issues.add(new Issue("I022", "B004", "U001", past1, today, true, today));

        // B005 (The Catcher in the Rye) - borrows
        issues.add(new Issue("I023", "B005", "U001", today, dueDate, false, ""));
        issues.add(new Issue("I024", "B005", "U002", past2, past1, true, past1));

        // Ensure at least 10 active borrows so dashboard shows 10 initially
        // Count current active (not returned)
        long active = issues.stream().filter(i -> !i.isReturned()).count();
        int nextId = 100;
        while (active < 10) {
            // create additional active issues cycling through books and users
            String iid = "I" + (100 + nextId);
            String bookId = "B00" + ((nextId % 5) + 1);
            String userId = (nextId % 2 == 0) ? "U001" : "U002";
            issues.add(new Issue(iid, bookId, userId, today, dueDate, false, ""));
            nextId++;
            active = issues.stream().filter(i -> !i.isReturned()).count();
            if (nextId > 200) break; // safety
        }
    }

    public static void save() {
        saveUsers(); saveBooks(); saveIssues();
    }

    public static void addUser(User u) { users.add(u); saveUsers(); }
    public static void addBook(Book b) { books.add(b); saveBooks(); }
    public static void addIssue(Issue i) { issues.add(i); saveIssues(); }
    public static String nextIssueId() {
        // Find max numeric part of existing issue IDs and increment
        int max = 0;
        for (Issue it : issues) {
            String id = it.getId().replaceAll("[^0-9]", "");
            try { int v = Integer.parseInt(id); if (v > max) max = v; } catch (Exception ignored) {}
        }
        int next = max + 1;
        return "I" + String.format("%03d", next);
    }
    public static void returnIssue(String issueId, String returnDate) {
        for (Issue it : issues) if (it.getId().equals(issueId) && !it.isReturned()) { it.markReturned(returnDate); break; }
        saveIssues();
    }

    public static java.util.List<Book> getBooks() { return new ArrayList<>(books); }
    public static java.util.List<User> getUsers() { return new ArrayList<>(users); }
    public static java.util.List<Issue> getIssues() { return new ArrayList<>(issues); }
    public static java.util.List<Issue> getActiveIssues() { return issues.stream().filter(i -> !i.isReturned()).toList(); }
    public static java.util.List<Issue> getIssuesByUser(String userId) { return issues.stream().filter(i -> i.getUserId().equals(userId)).toList(); }
    public static java.util.List<Issue> getOverdueIssues() { return issues.stream().filter(Issue::isOverdue).toList(); }
    public static java.util.List<Issue> getUpcomingDue() { return issues.stream().filter(i -> !i.isReturned() && i.getDaysUntilDue() > 0 && i.getDaysUntilDue() <= 3).toList(); }

    public static Book findBook(String id) { return books.stream().filter(b -> b.getId().equals(id)).findFirst().orElse(null); }
    public static User findUser(String email) { return users.stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst().orElse(null); }
    public static boolean isBookBorrowed(String bookId) { return getActiveIssues().stream().anyMatch(i -> i.getBookId().equals(bookId)); }

    private static void loadUsers() throws Exception {
        users.clear();
        if (!Files.exists(USERS_FILE)) return;
        try (BufferedReader r = Files.newBufferedReader(USERS_FILE, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length >= 4) users.add(new User(p[0], p[1], p[2], p[3]));
            }
        }
    }

    private static void loadBooks() throws Exception {
        books.clear();
        if (!Files.exists(BOOKS_FILE)) return;
        try (BufferedReader r = Files.newBufferedReader(BOOKS_FILE, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length >= 4) books.add(new Book(p[0], p[1], p[2], p[3]));
            }
        }
    }

    private static void loadIssues() throws Exception {
        issues.clear();
        if (!Files.exists(ISSUES_FILE)) return;
        try (BufferedReader r = Files.newBufferedReader(ISSUES_FILE, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length >= 7) {
                    boolean ret = "1".equals(p[5]);
                    issues.add(new Issue(p[0], p[1], p[2], p[3], p[4], ret, p[6]));
                }
            }
        }
    }

    private static void saveUsers() {
        try (BufferedWriter w = Files.newBufferedWriter(USERS_FILE, StandardCharsets.UTF_8)) {
            for (User u : users) w.write(u.getId() + "|" + u.getName() + "|" + u.getEmail() + "|" + u.getPasswordHash() + "\n");
        } catch (Exception ignored) {}
    }

    private static void saveBooks() {
        try (BufferedWriter w = Files.newBufferedWriter(BOOKS_FILE, StandardCharsets.UTF_8)) {
            for (Book b : books) w.write(b.getId() + "|" + b.getTitle() + "|" + b.getAuthor() + "|" + b.getCategory() + "\n");
        } catch (Exception ignored) {}
    }

    private static void saveIssues() {
        try (BufferedWriter w = Files.newBufferedWriter(ISSUES_FILE, StandardCharsets.UTF_8)) {
            for (Issue i : issues) w.write(i.getId() + "|" + i.getBookId() + "|" + i.getUserId() + "|" + i.getIssueDate() + "|" + i.getDueDate() + "|" + (i.isReturned() ? "1" : "0") + "|" + (i.getReturnDate() == null ? "" : i.getReturnDate()) + "\n");
        } catch (Exception ignored) {}
    }
}
