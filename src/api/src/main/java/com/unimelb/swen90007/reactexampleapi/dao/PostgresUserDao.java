package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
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
 user_role        VARCHAR(10) NOT NULL
 CHECK (user_role IN ('RIDER','DRIVER'))
 );
 */

public class PostgresUserDao implements UserDao {
    private final ConnectionProvider cp;
    private final String schema;

    public PostgresUserDao(ConnectionProvider cp) {
        this(cp, "app");
    }

    public PostgresUserDao(ConnectionProvider cp, String schema) {
        this.cp = cp;
        this.schema = schema;
    }

    @Override
    public User create(User user) throws DaoException, DuplicateEmailException {
        final String sql = """
            INSERT INTO %s.users (user_name, user_email, user_password, user_role)
            VALUES (?, ?, ?, ?)
            RETURNING user_id
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Insert returned no id");

                int newId = rs.getInt(1);
                return User.of(
                    newId, 
                    user.getName(), 
                    user.getEmail(), 
                    user.getPasswordHash(), 
                    user.getRole()
                );
            }
        } catch (SQLException e) {
            //if email not unique
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateEmailException("Email already exists", e);
            }
            throw new DaoException("UserDao.create failed", e);
        }
        catch (InvalidUserException e) {
            // should not happen
            throw new DaoException("UserDao.create create user object failed: " + e.getMessage(), e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    public Optional<User> findById(int id) throws DaoException {
        final String sql = """
            SELECT user_id, user_name, user_email, user_password, user_role
            FROM %s.users
            WHERE user_id = ?
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            } 
        } catch (InvalidUserException e) {
            // not possible
            throw new DaoException("UserDao.findById failed", e);
        } catch (SQLException e) {
            throw new DaoException("UserDao.findById failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) throws DaoException {
        final String sql = """
        SELECT user_id, user_name, user_email, user_password, user_role
        FROM %s.users
        WHERE user_email = ?
        """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            String canonicalEmail = EmailUtil.canonicalize(email);
            ps.setString(1, canonicalEmail);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            } 
        } catch (SQLException e) {
            throw new DaoException("UserDao.findByEmail failed", e);
        } catch (InvalidUserException e) {
            // should not happen
            throw new DaoException("UserDao.findByEmail create user object failed", e);
        }finally {
            cp.releaseConnection(c);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException, InvalidUserException {
        int id = rs.getInt("user_id");
        String name = rs.getString("user_name");
        String email = rs.getString("user_email");
        String passwordHash = rs.getString("user_password");
        Role role = Role.valueOf(rs.getString("user_role"));

        return User.of(id, name, email, passwordHash, role);
    }
}
