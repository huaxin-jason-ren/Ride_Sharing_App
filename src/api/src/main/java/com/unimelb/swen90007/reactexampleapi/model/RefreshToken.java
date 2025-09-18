package com.unimelb.swen90007.reactexampleapi.model;

public class RefreshToken {
    private String id;      // uuid
    private String tokenId; // bond with access token's jti
    private String email;

    // getters/setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTokenId() {
        return tokenId;
    }

    public void setTokenId(String tokenId) {
        this.tokenId = tokenId;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }


}
