package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;

import java.sql.*;
import java.util.Optional;

public class PostgresWalletDao implements WalletDao {
    private final ConnectionProvider cp;
    private final String schema;

    public PostgresWalletDao(ConnectionProvider cp) { this(cp, "app"); }
    public PostgresWalletDao(ConnectionProvider cp, String schema) { this.cp = cp; this.schema = schema; }

    @Override
    public Optional<Wallet> findByUserId(int userId) throws DaoException {
        final String sql = "SELECT balance_cents FROM %s.wallets WHERE user_id = ?".formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(new Wallet(userId, rs.getInt(1)));
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("WalletDao.findByUserId failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void ensure(int userId) throws DaoException {
        final String sql = "INSERT INTO %s.wallets(user_id, balance_cents) VALUES(?, 1000) ON CONFLICT (user_id) DO NOTHING".formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("WalletDao.ensure failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public boolean debitIfEnough(int userId, int amountCents) throws DaoException {
        final String sql = "UPDATE %s.wallets SET balance_cents = balance_cents - ? WHERE user_id = ? AND balance_cents >= ?".formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, amountCents);
            ps.setInt(2, userId);
            ps.setInt(3, amountCents);
            int updated = ps.executeUpdate();
            return updated > 0;
        } catch (SQLException e) {
            throw new DaoException("WalletDao.debitIfEnough failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void credit(int userId, int amountCents) throws DaoException {
        final String sql = "UPDATE %s.wallets SET balance_cents = balance_cents + ? WHERE user_id = ?".formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, amountCents);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("WalletDao.credit failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }

    @Override
    public void save(Wallet wallet) throws DaoException {
        final String sql = "UPDATE %s.wallets SET balance_cents = ? WHERE user_id = ?".formatted(schema);
        Connection c = cp.nextConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, wallet.getBalanceCents());
            ps.setInt(2, wallet.getUserId());
            int updated = ps.executeUpdate();
            if (updated == 0) throw new DaoException("save failed: wallet not found for user " + wallet.getUserId());
        } catch (SQLException e) {
            throw new DaoException("WalletDao.save failed", e);
        } finally {
            cp.releaseConnection(c);
        }
    }
}


