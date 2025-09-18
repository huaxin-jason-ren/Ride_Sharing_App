package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.RefreshToken;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.Optional;
import java.util.UUID;


/**
 * JDBC-backed implementation of RefreshTokenDao using PostgreSQL.
 *
 * Expected schema:


     CREATE TABLE app.refresh_token (
     id uuid NOT NULL UNIQUE,
     token_id VARCHAR(36) NOT NULL,
     email VARCHAR(255) NOT NULL,
     PRIMARY KEY (id)
     );

     CREATE INDEX refresh_token_email
     ON app.refresh_token (email);

 */

@Repository
public class PostgresRefreshTokenDao implements RefreshTokenDao {

    private final ConnectionProvider cp;
    private final String schema;

    public PostgresRefreshTokenDao(ConnectionProvider cp) {
        this(cp, "app");
    }

    public PostgresRefreshTokenDao(ConnectionProvider cp, String schema) {
        this.cp = cp;
        this.schema = schema;
    }

    @Override
    public Optional<RefreshToken> get(String id) {
        final String sql = """
            SELECT id, token_id, email
            FROM %s.refresh_token
            WHERE id = ?::uuid
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, UUID.fromString(id));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("RefreshTokenRepository.get failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void save(RefreshToken t) {
        final String sql = """
            INSERT INTO %s.refresh_token (id, token_id, email)
            VALUES (?::uuid, ?, ?)
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, UUID.fromString(t.getId()));
            ps.setString(2, t.getTokenId());
            ps.setString(3, t.getEmail());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("RefreshTokenRepository.save failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void delete(String id) {
        final String sql = """
            DELETE FROM %s.refresh_token
            WHERE id = ?::uuid
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, UUID.fromString(id));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("RefreshTokenRepository.delete failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void deleteAllForEmail(String email) {
        final String sql = """
            DELETE FROM %s.refresh_token
            WHERE email = ?
            """.formatted(schema);

        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("RefreshTokenRepository.deleteAllForUsername failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    private RefreshToken mapRow(ResultSet rs) throws SQLException {
        RefreshToken rt = new RefreshToken();
        rt.setId(rs.getObject("id").toString());
        rt.setTokenId(rs.getString("token_id"));
        rt.setEmail(rs.getString("email"));
        return rt;
    }
}
