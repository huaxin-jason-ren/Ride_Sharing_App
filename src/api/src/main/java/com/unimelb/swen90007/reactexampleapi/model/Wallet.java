package com.unimelb.swen90007.reactexampleapi.model;

import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;

/** Simple wallet model representing a user's balance in cents. */
public class Wallet {
    private final int userId;
    private int balanceCents;
    private int version;

    public Wallet(int userId, int balanceCents, int version) {
        if (balanceCents < 0) throw new IllegalArgumentException("balanceCents must be >= 0");

        this.userId = userId;
        this.balanceCents = balanceCents;
        this.version = version;
    }

    public static Wallet create(int userId) {
        Wallet wallet = new Wallet(userId, 0, 1);

        UnitOfWork.registerNew(wallet);
        return wallet;
    }

    public int getUserId() { return userId; }
    public int getBalanceCents() { return balanceCents; }
    public int getVersion() { return version; }
    
    public void debitIfEnough(int amountCents) {
        if (amountCents < 0) throw new IllegalArgumentException("amountCents must be >= 0");
        if (balanceCents < amountCents) throw new IllegalArgumentException("Insufficient funds");
        this.balanceCents -= amountCents;
        UnitOfWork.registerDirty(this);
    }
    
    public void credit(int amountCents) {
        if (amountCents < 0) throw new IllegalArgumentException("amountCents must be >= 0");
        this.balanceCents += amountCents;
        UnitOfWork.registerDirty(this);
    }
    
    /**
     * Set balance directly (for wallet updates).
     * Registers with UoW for tracking changes.
     */
    public void setBalanceCents(int balanceCents) {
        if (balanceCents < 0) throw new IllegalArgumentException("balanceCents must be >= 0");
        this.balanceCents = balanceCents;
        UnitOfWork.registerDirty(this);
    }
}


