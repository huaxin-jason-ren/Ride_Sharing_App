package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;

/** Orchestrates wallet operations; Services should use this instead of DAOs directly. */
public class WalletService {
    private final WalletDao walletDao;

    public WalletService(WalletDao walletDao) { this.walletDao = walletDao; }

    public void ensureWallet(int userId) {
        try { walletDao.ensure(userId); }
        catch (DaoException e) { throw new RuntimeException("ensureWallet failed", e); }
    }

    public boolean debitIfEnough(int userId, int amountCents) {
        try { return walletDao.debitIfEnough(userId, amountCents); }
        catch (DaoException e) { throw new RuntimeException("debitIfEnough failed", e); }
    }

    public void credit(int userId, int amountCents) {
        try { walletDao.credit(userId, amountCents); }
        catch (DaoException e) { throw new RuntimeException("credit failed", e); }
    }

    public int getBalance(int userId) {
        try { 
            return walletDao.findByUserId(userId)
                .map(w -> w.getBalanceCents())
                .orElse(0);
        }
        catch (DaoException e) { throw new RuntimeException("getBalance failed", e); }
    }
}


