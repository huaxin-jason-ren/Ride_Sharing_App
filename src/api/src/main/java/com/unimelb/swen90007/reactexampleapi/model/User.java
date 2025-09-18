package com.unimelb.swen90007.reactexampleapi.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.util.Locale;


public abstract class User {
    public enum Role {
        RIDER,DRIVER
    }

    private final int id;
    private final String name;
    private final String email;
    //will implement next week
    @JsonIgnore
    private String passwordHash;
    private final Role role;

    public User(int id, String name, String email,String passwordHash, Role role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }



    //for new registration no id
    public User( String name, String email, String passwordHash,Role role) {
        this(0, name, email, passwordHash,role); // default id=0
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }



    // helper function
    public static User of(int id, String name, String email, String passwordHash, Role role) {
        return (role == Role.RIDER)
                ? new Rider(id, name, email, passwordHash)
                : new Driver(id, name, email, passwordHash);
    }
    public static User register(String name, String email, String rawPassword, Role role) {
        if (isBlank(name) || isBlank(email) || isBlank(rawPassword) || role == null)
            throw new IllegalArgumentException("name, email, password, role are required");
        if (name.length() < 2 || rawPassword.length() < 6)
            throw new IllegalArgumentException("name too short / password too short");
        if (!email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("invalid email");

        String hash = BCrypt.hashpw(rawPassword, BCrypt.gensalt());
        return User.of(0, name.trim(), email.trim().toLowerCase(Locale.ROOT), hash, role);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }




}
