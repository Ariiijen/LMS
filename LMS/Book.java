public class Book {
    private final String id, title, author, category;

    public Book(String id, String title, String author, String category) {
        this.id = id; this.title = title; this.author = author; this.category = category;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getCategory() { return category; }

    @Override
    public String toString() { return title + " by " + author + " [" + category + "]"; }
}
