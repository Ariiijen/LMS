import java.text.SimpleDateFormat;
import java.util.Date;

public class Issue {
    private final String id, bookId, userId, issueDate, dueDate;
    private boolean returned;
    private String returnDate;

    public Issue(String id, String bookId, String userId, String issueDate, String dueDate, boolean returned, String returnDate) {
        this.id = id; this.bookId = bookId; this.userId = userId; this.issueDate = issueDate;
        this.dueDate = dueDate; this.returned = returned; this.returnDate = returnDate;
    }

    public String getId() { return id; }
    public String getBookId() { return bookId; }
    public String getUserId() { return userId; }
    public String getIssueDate() { return issueDate; }
    public String getDueDate() { return dueDate; }
    public boolean isReturned() { return returned; }
    public String getReturnDate() { return returnDate; }

    public void markReturned(String returnDate) {
        this.returned = true;
        this.returnDate = returnDate;
    }

    public boolean isOverdue() {
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            Date due = fmt.parse(dueDate);
            return !returned && new Date().after(due);
        } catch (Exception e) { return false; }
    }

    public int getDaysUntilDue() {
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            Date due = fmt.parse(dueDate);
            long diff = due.getTime() - new Date().getTime();
            return (int) (diff / (1000L * 60 * 60 * 24));
        } catch (Exception e) { return 0; }
    }

    @Override
    public String toString() {
        Book b = Database.findBook(bookId);
        String title = b == null ? bookId : b.getTitle();
        return title + " - Due: " + dueDate + (isOverdue() ? " [OVERDUE]" : "");
    }
}
