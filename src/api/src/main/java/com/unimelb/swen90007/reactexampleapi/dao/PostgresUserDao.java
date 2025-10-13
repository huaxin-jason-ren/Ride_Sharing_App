package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC-backed implementation of UserDao using PostgreSQL.
 *
 * Expected schema:
 CREATE TABLE IF NOT EXISTS app.users(
 user_id     SERIAL PRIMARY KEY,   -- auto increment identity
 user_name        VARCHAR(100) NOT NULL,
 user_email       VARCHAR(255) UNIQUE NOT NULL,
 user_password    VARCHAR(255) NOT NULL,
 user_role        VARCHAR(10) NOT NULL,
 version          INTEGER NOT NULL DEFAULT 1,
 CHECK (user_role IN ('RIDER','DRIVER'))
 );
 */

public class PostgresUserDao extends Dao implements UserDao {
    final String fieldsWithoutUserId = "user_name, user_email, user_password, user_role, version";
    final String fields = "user_id, " + fieldsWithoutUserId;

    private static final PostgresUserDao instance = new PostgresUserDao();

    public static PostgresUserDao getInstance() {
        return instance;
    }

    @Override
    public Optional<User> findByEmail(Connection conn, String email) throws DaoException {
        final String sql = """
        SELECT %s
        FROM %s.users
        WHERE user_email = ?
        """.formatted(fields, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String canonicalEmail = EmailUtil.canonicalize(email);
            ps.setString(1, canonicalEmail);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapRow(rs);
                    // Eagerly load wallet
                    loadWallet(conn, user);
                    // Eagerly load schedule if user is a driver
                    if (user.isDriver()) {
                        loadSchedule(conn, (Driver) user);
                    }
                    return Optional.of(user);
                }
                return Optional.empty();
            } 
        } catch (SQLException e) {
            throw new DaoException("UserDao.findByEmail failed", e);
        } catch (InvalidUserException e) {
            // should not happen
            throw new DaoException("UserDao.findByEmail create user object failed", e);
        }
    }

    @Override
    public Optional<User> findById(Connection conn, int id) throws DaoException {
        final String sql = """
            SELECT %s
            FROM %s.users
            WHERE user_id = ?
            """.formatted(fields, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = mapRow(rs);
                    // Eagerly load wallet
                    loadWallet(conn, user);
                    // Eagerly load schedule if user is a driver
                    if (user.isDriver()) {
                        loadSchedule(conn, (Driver) user);
                    }
                    return Optional.of(user);
                }
                return Optional.empty();
            } 
        } catch (InvalidUserException e) {
            // not possible
            throw new DaoException("UserDao.findById failed: " + e.getMessage(), e);
        } catch (SQLException e) {
            throw new DaoException("UserDao.findById failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void insert(Connection conn, User user) throws DaoException, DuplicateException {
        final String sql = """
            INSERT INTO %s.users (%s)
            VALUES (?, ?, ?, ?, ?)
            RETURNING user_id
            """.formatted(schema, fieldsWithoutUserId);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setInt(5, user.getVersion());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");

                int newId = rs.getInt(1);
                user.setId(newId);
            }
        } catch (SQLException e) {
            //if email not unique
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateException("Email already exists", e);
            }
            throw new DaoException("UserDao.create failed", e);
        }
    }

    @Override
    public void update(Connection conn, User user) throws DaoException {
        throw new DaoException("UserDao.update not implemented");
    }

    private User mapRow(ResultSet rs) throws SQLException, InvalidUserException {
        int id = rs.getInt("user_id");
        String name = rs.getString("user_name");
        String email = rs.getString("user_email");
        String passwordHash = rs.getString("user_password");
        Role role = Role.valueOf(rs.getString("user_role"));
        int version = rs.getInt("version");

        return User.of(id, name, email, passwordHash, role, version);
    }

    private void loadWallet(Connection conn, User user) throws DaoException {
        try {
            var optWallet = WalletDao.getInstance().findByUserId(conn, user.getId());
            if (optWallet.isPresent()) {
                user.setWallet(optWallet.get());
            } else {
                // Create wallet in memory only (not persisted)
                Wallet wallet = new Wallet(user.getId(), 0, 1);
                user.setWallet(wallet);
            }
        } catch (Exception e) {
            throw new DaoException("Failed to load wallet for user " + user.getId(), e);
        }
    }

    private void loadSchedule(Connection conn, Driver driver) throws DaoException {
        try {
            var optSchedule = ScheduleDao.getInstance().findByDriverId(conn, driver.getId());
            if (optSchedule.isPresent()) {
                driver.setSchedule(optSchedule.get());
            } else {
                // Create schedule in memory only (not persisted)
                Schedule schedule = Schedule.createBlankInMemory(driver.getId());
                driver.setSchedule(schedule);
            }
        } catch (Exception e) {
            throw new DaoException("Failed to load schedule for driver " + driver.getId(), e);
        }
    }
}
