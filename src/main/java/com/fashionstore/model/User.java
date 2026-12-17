package com.fashionstore.model;
public abstract class User {

    private long id;
    private String email;
    private String passwordHash;
    private boolean active = true;
    private long authVersion;

    public User() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public long getAuthVersion() { return authVersion; }

    public void setAuthVersion(long authVersion) { this.authVersion = authVersion; }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
