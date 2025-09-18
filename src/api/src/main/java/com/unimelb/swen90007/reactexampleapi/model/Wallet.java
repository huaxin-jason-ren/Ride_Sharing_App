package com.unimelb.swen90007.reactexampleapi.model;

/** Simple wallet model representing a user's balance in cents. */
public class Wallet {
    private final int userId;
    private int balanceCents;

    public Wallet(int userId, int balanceCents) {
        if (userId <= 0) throw new IllegalArgumentException("Invalid userId");
        if (balanceCents < 0) throw new IllegalArgumentException("balanceCents must be >= 0");
        this.userId = userId;
        this.balanceCents = balanceCents;
    }

    public int getUserId() { return userId; }
    public int getBalanceCents() { return balanceCents; }
    
    public void debitIfEnough(int amountCents) {
        if (amountCents < 0) throw new IllegalArgumentException("amountCents must be >= 0");
        if (balanceCents < amountCents) throw new IllegalArgumentException("Insufficient funds");
        this.balanceCents -= amountCents;
    }
    
    public void credit(int amountCents) {
        if (amountCents < 0) throw new IllegalArgumentException("amountCents must be >= 0");
        this.balanceCents += amountCents;
    }
}


