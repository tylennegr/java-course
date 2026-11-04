package model;

public class Credentials {
    private long id;
    private String passwordHash;

    public Credentials() {
    }

    public Credentials(long id, String passwordHash) {
        this.id = id;
        this.passwordHash = passwordHash;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
