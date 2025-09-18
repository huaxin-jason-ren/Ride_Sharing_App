package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;

import java.util.Optional;

public interface WalletDao {
    Optional<Wallet> findByUserId(int userId) throws DaoException;
    void ensure(int userId) throws DaoException; // create if absent (balance 0)
    boolean debitIfEnough(int userId, int amountCents) throws DaoException; // atomic: returns true if debited
    void credit(int userId, int amountCents) throws DaoException; // add funds
    void save(Wallet wallet) throws DaoException; // persist updated domain object
}


