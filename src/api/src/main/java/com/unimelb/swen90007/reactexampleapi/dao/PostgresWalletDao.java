package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresWalletDao extends Dao implements WalletDao {
    final String fieldsWithoutUserId = "balance_cents, version";
    final String fields = "user_id, " + fieldsWithoutUserId;

    private static final PostgresWalletDao instance = new PostgresWalletDao();

    public static PostgresWalletDao getInstance() {
        return instance;
    }

    public Optional<Wallet> findByUserId(Connection conn, int userId) throws DaoException {
        final String sql = "SELECT %s FROM %s.wallets WHERE user_id = ?"
        .formatted(fields, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(
                    new Wallet(
                        rs.getInt("user_id"),
                        rs.getInt("balance_cents"),
                        rs.getInt("version")
                    )
                    );
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("WalletDao.findByUserId failed", e);
        }
    }

    public Optional<Wallet> findByUserIdForUpdate(Connection conn, int userId) throws DaoException {
        final String sql = "SELECT %s FROM %s.wallets WHERE user_id = ? FOR UPDATE"
        .formatted(fields, schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(
                    new Wallet(
                        rs.getInt("user_id"),
                        rs.getInt("balance_cents"),
                        rs.getInt("version")
                    )
                    );
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("WalletDao.findByUserIdForUpdate failed", e);
        }
    }

    public List<Wallet> findByUserIdsForUpdate(Connection conn, List<Integer> userIds) throws DaoException {
        if (userIds == null || userIds.isEmpty()) return java.util.List.of();

        final String sql = "SELECT %s FROM %s.wallets WHERE user_id = ANY (?) ORDER BY user_id FOR UPDATE"
            .formatted(fields, schema);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Array arr = conn.createArrayOf("integer", userIds.toArray());
            ps.setArray(1, arr);
            List<Wallet> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Wallet(
                        rs.getInt("user_id"),
                        rs.getInt("balance_cents"),
                        rs.getInt("version")
                    ));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DaoException("WalletDao.findByUserIdsForUpdate failed", e);
        }
    }

    @Override
    public void insert(Connection conn, Wallet wallet) throws DaoException, DuplicateException {
        final String sql = "INSERT INTO %s.wallets (%s) VALUES(?, ?, ?)".formatted(schema, fields);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, wallet.getUserId());
            ps.setInt(2, wallet.getBalanceCents());
            ps.setInt(3, wallet.getVersion());
            
            int updated = ps.executeUpdate();
            if (updated == 0) throw new DuplicateException("Wallet already exists");
        } catch (SQLException e) {
            e.printStackTrace();
            throw new DaoException("WalletDao.insert failed", e);
        }
    }

    @Override
    public void update(Connection conn, Wallet wallet) throws DaoException, VersionMismatchedException {
        final String sql = "UPDATE %s.wallets SET balance_cents = ?, version = version + 1 WHERE user_id = ? AND version = ?".formatted(schema);

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, wallet.getBalanceCents());
            ps.setInt(2, wallet.getUserId());
            ps.setInt(3, wallet.getVersion());

            int updated = ps.executeUpdate();
            if (updated == 0) throw new VersionMismatchedException("updated failed: wallet version mismatched for user " + wallet.getUserId());
        } catch (SQLException e) {
            throw new DaoException("WalletDao.save failed", e);
        }
    }
}


