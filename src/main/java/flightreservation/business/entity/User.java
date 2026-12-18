package flightreservation.business.entity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Abstract base class of all user accounts. Passwords are stored as SHA-256 hashes. */
public abstract class User {
    protected int userId;
    protected String username;
    protected String password; // SHA-256 hash, never the plain text
    protected String name;
    protected String email;
    protected String phone;

    protected User(int userId, String username, String plainPassword, String name, String email, String phone) {
        this.userId = userId;
        this.username = username;
        this.password = plainPassword == null ? null : hash(plainPassword);
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    /** Compares the given plain-text password with the stored hash. */
    public boolean checkPassword(String password) {
        return password != null && this.password != null && this.password.equals(hash(password));
    }

    public abstract Role getRole();

    private static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return password; }
    public void setPasswordHash(String hash) { this.password = hash; }
    public void setPassword(String plain) { this.password = hash(plain); }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return name + " (" + username + ")";
    }
}
