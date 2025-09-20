package com.unimelb.swen90007.reactexampleapi.model;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InsufficientFundsException;

public class Rider extends User{
    protected Rider(int id, String name, String email, String passwordHash) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.RIDER);
    }

    public Ride requestRide(Quote quote, Wallet wallet) throws InvalidRideException, InvalidPostcodeException, InsufficientFundsException {
        // Check if the rider has enough funds
        int balance = wallet.getBalanceCents();
        if (balance < quote.getPriceCents()) {
            throw new InsufficientFundsException("Insufficient funds");
        }

        return Ride.create(this.getId(), quote.getPickupPostcode(), quote.getDropPostcode(), quote.getScheduledAt(), quote.getPriceCents());
    }
}
