package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import java.util.Optional;
import java.sql.Connection;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;

public interface WalletDao extends DaoInterface<Wallet> {
    public static WalletDao getInstance() {
        return PostgresWalletDao.getInstance();
    }

    Optional<Wallet> findByUserId(Connection conn, int userId) throws DaoException;

    // Locking reads for pessimistic concurrency control
    Optional<Wallet> findByUserIdForUpdate(Connection conn, int userId) throws DaoException;

    
}


