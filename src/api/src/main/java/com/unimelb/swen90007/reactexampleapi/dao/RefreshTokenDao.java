package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.model.RefreshToken;
import java.util.Optional;

public interface RefreshTokenDao {
    Optional<RefreshToken> get(String id);
    void save(RefreshToken t);
    void delete(String id);
    void deleteAllForEmail(String email);
}
