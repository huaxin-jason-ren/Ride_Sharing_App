package com.unimelb.swen90007.reactexampleapi.dao;

/**
 * Options for eager loading related objects in DAO queries.
 * Allows mix-and-match combinations for flexible data loading.
 */
public enum EagerLoadOption {
    WALLET,
    SCHEDULE,
    CURRENT_RIDE
}
