# Test Data for 8AM Express Application

This document describes the pre-populated test data available in the deployed 8AM Express application. The database contains realistic sample data to enable comprehensive testing of all application features.

## Quick Access Information

**All test users have the password: `password123`**

## Test Users

### 1. Rider with Sufficient Balance
- **Name:** Sarah Johnson
- **Email:** `sarah.johnson@email.com`
- **Role:** RIDER
- **Wallet Balance:** $10,000.00 (1,000,000 cents)
- **Purpose:** Test successful ride request flow from login to ride creation

### 2. Rider with Insufficient Balance
- **Name:** Michael Chen
- **Email:** `michael.chen@email.com`
- **Role:** RIDER
- **Wallet Balance:** $5.00 (500 cents)
- **Purpose:** Test failed ride request due to insufficient funds

### 3. Driver
- **Name:** David Rodriguez
- **Email:** `david.rodriguez@email.com`
- **Role:** DRIVER
- **Schedule:** No schedule set by default (available to accept any rides)
- **Purpose:** Test driver functionality (view rides, accept rides)


## Test Scenarios

### Scenario 1: Successful Ride Request Flow
1. **Login as:** `sarah.johnson@email.com` / `password123`
2. **Navigate to:** Request Ride page
3. **Enter:** 
   - Pickup postcode: `3000`
   - Drop postcode: `3006`
4. **Expected Result:** Ride request created successfully (price: $40.00, Metro Fare (Zone 1))

### Scenario 2: Insufficient Funds Error
1. **Login as:** `michael.chen@email.com` / `password123`
2. **Navigate to:** Request Ride page
3. **Enter:**
   - Pickup postcode: `3000`
   - Drop postcode: `3006`
4. **Expected Result:** Error message "Insufficient funds" (balance: $5.00, required: $40.00)

### Scenario 3: Driver Accept Ride
1. **Login as:** `david.rodriguez@email.com` / `password123`
2. **Navigate to:** Driver rides page
3. **Expected Result:** See available ride requests (driver has no schedule restrictions by default)
4. **Action:** Accept a ride request
5. **Expected Result:** Ride status changes to "ACCEPTED"
6. **Optional:** Navigate to Schedule page to set availability restrictions if needed

## Testing Notes

1. **Active Ride Constraint:** Each rider can only have one active ride (REQUESTED, ACCEPTED, or ENROUTE status)
2. **Driver Availability:** By default, drivers have no schedule restrictions and can accept any available rides. Drivers can optionally set availability schedules on the Schedule page to restrict when they can accept rides.
3. **Balance Validation:** Riders must have sufficient balance before ride creation
4. **State Transitions:** Rides follow strict state transitions (REQUESTED → ACCEPTED → ENROUTE → COMPLETED)

## Additional Test Data

The database includes:
- **Refresh tokens:** For testing authentication flows
- **Driver schedules:** Can be created by drivers for availability tracking

