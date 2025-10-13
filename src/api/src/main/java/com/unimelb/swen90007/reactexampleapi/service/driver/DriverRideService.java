package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.PaymentRecord;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.RideNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public class DriverRideService {
    public List<Ride> listAvailable(int driverId) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            List<Ride> rides = RideDao.getInstance().findAvailable(conn);
            Driver driver = findDriverById(conn, driverId);
            
            // Load driver's schedule for foreign key mapping
            var scheduleOpt = ScheduleDao.getInstance().findByDriverId(conn, driverId);
            Schedule schedule = scheduleOpt.orElse(Schedule.createBlank(driverId));
            driver.setSchedule(schedule);

            java.util.ArrayList<Ride> visibleRides = new java.util.ArrayList<>();
            for (Ride r : rides) {
                if (driver.canSeeRide(r)) {
                    visibleRides.add(r);
                }
            }

            UnitOfWork.commit();
            return visibleRides;
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("DriverRideService.listAvailable RideDao.findAvailable failed", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public Ride accept(int rideId, int driverId) throws DriverNotAvailableException, InvalidRideStateException, ActiveRideException, InternalServiceException, RideNotFoundException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            // Load ride and driver
            Ride ride = findById(conn, rideId);
            Driver driver = findDriverById(conn, driverId);
            
            // Load driver's schedule for foreign key mapping
            var scheduleOpt = ScheduleDao.getInstance().findByDriverId(conn, driverId);
            Schedule schedule = scheduleOpt.orElse(Schedule.createBlank(driverId));
            driver.setSchedule(schedule);

            // Accept the ride
            driver.acceptRide(ride);

            UnitOfWork.commit();
            return ride;
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("DriverRideService.accept RideDao.assignDriver failed", e);
        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } finally {
            UnitOfWork.end();
        }
    }

    public Optional<Ride> getCurrent(int driverId) throws InternalServiceException, UserNotFoundException {
        try { 
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();
            
            Driver driver = findDriverById(conn, driverId);
            
            // Load driver's current ride for foreign key mapping
            var rideOpt = RideDao.getInstance().findCurrentForDriver(conn, driverId);
            if (rideOpt.isPresent()) {
                driver.setCurrentRide(rideOpt.get());
            }
            
            Optional<Ride> ride = driver.getCurrentRide();

            UnitOfWork.commit();
            return ride;
        }
        catch (DuplicateException | VersionMismatchedException | DaoException e) { 
            throw new InternalServiceException("DriverRideService.getCurrent RideDao.findCurrentForDriver failed", e); 
        } finally {
            UnitOfWork.end();
        }
    }

    public Ride completeRide(int rideId, int driverId) throws InvalidRideStateException, InternalServiceException, RideNotFoundException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            // Load ride and driver
            Ride ride = findById(conn, rideId);
            Driver driver = findDriverById(conn, driverId);
            
            // Complete the ride (transition from ENROUTE to COMPLETED)
            ride.complete(driver);
            
            // Get rider and driver objects using foreign key mapping (already loaded)
            Rider rider = ride.getRider();
            Driver driverObj = ride.getDriver();
            
            // Get wallets using lazy loading
            Wallet riderWallet = rider.getWallet(conn);
            Wallet driverWallet = driverObj.getWallet(conn);
            
            // Process payment
            int ridePrice = ride.getPriceCents();
            riderWallet.debitIfEnough(ridePrice);  // Deduct from rider
            driverWallet.credit(ridePrice);        // Credit to driver
            
            // Create payment record
            PaymentRecord.create(ride.getId(), ridePrice);
            
            UnitOfWork.commit();
            return ride;
        } catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("DriverRideService.completeRide failed", e);
        } catch (VersionMismatchedException e) {
            throw new InvalidRideStateException("Ride version mismatch", e);
        } finally {
            UnitOfWork.end();
        }
    }

    private Ride findById(Connection conn, int rideId) throws InternalServiceException, RideNotFoundException {
        try { 
            Optional<Ride> ride = RideDao.getInstance().findById(conn, rideId);
            if (ride.isEmpty()) {
                throw new RideNotFoundException("Ride not found: " + rideId);
            }
            return ride.get();
        }
        catch (DaoException e) { 
            throw new InternalServiceException("DriverRideService.getById RideDao.findById failed", e); 
        }
    }

    private Driver findDriverById(Connection conn, int driverId) throws UserNotFoundException, DaoException {
        var user = UserDao.getInstance().findById(conn, driverId);
        if (user.isEmpty() || !user.get().isDriver()) {
            throw new UserNotFoundException("User not found");
        }
        return (Driver) user.get();
    }
}
