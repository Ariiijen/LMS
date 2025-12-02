import java.util.*;

public class User {
    private final String id, name, email;
    private final String passwordHash;

    public User(String id, String name, String email, String passwordHash) {
        this.id = id; this.name = name; this.email = email; this.passwordHash = passwordHash;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }

    public boolean verifyPassword(String plain) {
        return HashUtils.verifyPassword(plain, passwordHash);
    }

    @Override
    public String toString() { return name + " (" + email + ")"; }
}
