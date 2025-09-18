package com.unimelb.swen90007.reactexampleapi.model;

//dto
public class TokenDto {
    private String accessToken;
    private String refreshTokenId;
    // getters/setters

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshTokenId() {
        return refreshTokenId;
    }

    public void setRefreshTokenId(String refreshTokenId) {
        this.refreshTokenId = refreshTokenId;
    }
}
