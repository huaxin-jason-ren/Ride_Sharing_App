package com.unimelb.swen90007.reactexampleapi.service.rider;

import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.RideService;

import java.time.Instant;
import java.util.Optional;

public class RiderRideService {
    private final RideService rides;

    public RiderRideService(RideService rides) { this.rides = rides; }

    /** Get a price/ETA quote (no persistence). */
    public RideService.Quote quote(String pickupPostcode, String dropPostcode, Instant when) {
        return rides.quote(pickupPostcode, dropPostcode, when);
    }

    /** Persist a requested ride with computed price. */
    public Ride requestRide(int riderId, String pickupPostcode, String dropPostcode,
                            Instant when, Integer expectedPriceCents) {
        return rides.requestRide(riderId, pickupPostcode, dropPostcode, when, expectedPriceCents);
    }

    public Optional<Ride> getCurrent(int riderId) { return rides.getCurrentForRider(riderId); }

    public Ride getById(int id) { return rides.getById(id); }
}
