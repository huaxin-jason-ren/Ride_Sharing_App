package com.unimelb.swen90007.reactexampleapi.model;

import org.springframework.security.crypto.bcrypt.BCrypt;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserRoleException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;

public abstract class User {
    public enum Role {
        RIDER, DRIVER
    }

    private final int id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;

    protected User(int id, String name, String email, String passwordHash, Role role) throws InvalidUserException {
        if (StringUtil.isBlank(name)) throw new InvalidUserException("name is required");
        if (StringUtil.isBlank(email)) throw new InvalidUserException("email is required");
        if (StringUtil.isBlank(passwordHash)) throw new InvalidUserException("password is required");
        if (role == null) throw new InvalidUserException("role is required");

        if (name.length() < 2) throw new InvalidUserException("name too short");
        if (!EmailUtil.isValid(email)) throw new InvalidUserException("invalid email");

        this.id = id;
        this.name = name;
        this.email = EmailUtil.canonicalize(email);
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }

    public static User create(String name, String email, String rawPassword, Role role) throws InvalidUserException {
       if (rawPassword == null) throw new InvalidUserException("password is required");
       if (rawPassword.length() < 6) throw new InvalidUserException("password too short");

        String passwordHash = BCrypt.hashpw(rawPassword, BCrypt.gensalt());

        return User.of(0, name, email, passwordHash, role);
    }

    public static User of(int id, String name, String email, String passwordHash, Role role) throws InvalidUserException {
        return (role == Role.RIDER)
                ? new Rider(id, name, email, passwordHash)
                : new Driver(id, name, email, passwordHash);
    }

    public static Role roleFromString(String roleStr) throws InvalidUserRoleException {
        if (roleStr == null) throw new InvalidUserRoleException("role is required");

        try {
            return Role.valueOf(roleStr.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new InvalidUserRoleException("invalid role");
        }
    }

    public boolean isDriver() {
        return role == Role.DRIVER;
    }

    public boolean isRider() {
        return role == Role.RIDER;
    }
}
