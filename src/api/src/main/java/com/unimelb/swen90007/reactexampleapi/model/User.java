package com.unimelb.swen90007.reactexampleapi.model;

import java.sql.Connection;

import org.springframework.security.crypto.bcrypt.BCrypt;

import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserRoleException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;

public abstract class User {
    public enum Role {
        RIDER, DRIVER
    }

    private int id;
    private final String name;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private int version;

    protected Wallet wallet;

    protected User(int id, String name, String email, String passwordHash, Role role, int version) throws InvalidUserException {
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
        this.version = version;
        
        this.wallet = null;
    }

    public void setId(int id) { this.id = id; }


    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }
    public int getVersion() { return version; }

    public Wallet getWallet(Connection conn) throws DaoException { 
        if (wallet == null) {
            var optWallet = WalletDao.getInstance().findByUserId(conn, id);
            if (optWallet.isPresent()) {
                wallet = optWallet.get();
            }
            else {
                wallet = Wallet.create(id);
            }
        }
        return wallet;
    }

    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
    }

    public static User create(String name, String email, String rawPassword, Role role) throws InvalidUserException {
       if (rawPassword == null) throw new InvalidUserException("password is required");
       if (rawPassword.length() < 6) throw new InvalidUserException("password too short");

        String passwordHash = BCrypt.hashpw(rawPassword, BCrypt.gensalt());

        User user = User.of(0, name, email, passwordHash, role, 1);
        
        UnitOfWork.registerNew(user);
        return user;
    }

    public static User of(int id, String name, String email, String passwordHash, Role role, int version) throws InvalidUserException {
        return (role == Role.RIDER)
                ? new Rider(id, name, email, passwordHash, version)
                : new Driver(id, name, email, passwordHash, version);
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
