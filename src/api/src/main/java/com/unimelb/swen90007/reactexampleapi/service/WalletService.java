package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;

/** Orchestrates wallet operations; Services should use this instead of DAOs directly. */
public class WalletService {
    private final WalletDao dao;

    public WalletService(WalletDao walletDao) { 
        this.dao = walletDao; 
    }

    public Wallet findByUserId(int userId) throws InternalServiceException {
        try {
            return dao.findByUserId(userId).orElseGet(() -> new Wallet(userId, 0));
        } catch (DaoException e) {
            throw new InternalServiceException("WalletService.getByUserId WalletDao.findByUserId failed", e);
        }
    }

    public boolean debitIfEnough(int userId, int amountCents) {
        try {
            Wallet wallet = dao.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found for user " + userId));
            try {
                wallet.debitIfEnough(amountCents); // domain logic
            } catch (IllegalArgumentException e) {
                return false; // insufficient funds or invalid amount
            }
            dao.save(wallet); // persist updated balance
            return true;
        } catch (DaoException e) { throw new RuntimeException("debitIfEnough failed", e); }
    }

    public void credit(int userId, int amountCents) {
        try {
            Wallet wallet = dao.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found for user " + userId));
            wallet.credit(amountCents); // domain logic
            dao.save(wallet);     // persist updated balance
        } catch (DaoException e) { throw new RuntimeException("credit failed", e); }
    }
}


