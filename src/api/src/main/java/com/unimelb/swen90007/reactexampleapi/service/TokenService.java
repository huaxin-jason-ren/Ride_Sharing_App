package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.RefreshTokenDao;

import com.unimelb.swen90007.reactexampleapi.model.RefreshToken;
import com.unimelb.swen90007.reactexampleapi.model.TokenDto;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.UUID;


public class TokenService {
    private final RefreshTokenDao dao;
    private final String issuer;
    private final long ttlSeconds;
    private final String secret;
    private SecretKey key;

    public TokenService(RefreshTokenDao dao, String issuer, long ttlSeconds, String secret){
        this.dao = dao; this.issuer = issuer; this.ttlSeconds = ttlSeconds; this.secret = secret;
    }


    //Parse and validate a JWT string into a Spring Authentication object.
    public UsernamePasswordAuthenticationToken readToken(String jwt) {
        try {
            var jws = parser().parseClaimsJws(jwt);
            var claims = jws.getBody();
            String email = claims.get("email", String.class);

            var roles = (List<String>) claims.get("authorities");
            var auths = roles.stream().map(SimpleGrantedAuthority::new).toList();
            return new UsernamePasswordAuthenticationToken(email, null, auths);
        } catch (ExpiredJwtException e) {
            throw new CredentialsExpiredException("token expired");
        } catch (JwtException e) {
            throw new BadCredentialsException("bad token");
        }
    }

    //Create a new access+refresh token pair for a user.
    public TokenDto createToken(UserDetails user) { return generate(user.getUsername(), user.getAuthorities()); }

    //Refresh a token pair
    public TokenDto refresh(String accessToken, String refreshId) {
        Claims claims;
        try {
            claims = parser().parseClaimsJws(accessToken).getBody();
        } catch (ExpiredJwtException ex) {
            claims = ex.getClaims();
        }

        var refresh = dao.get(refreshId).orElseThrow(() -> new BadCredentialsException("bad refresh token"));
        if (!refresh.getTokenId().equals(claims.getId())) throw new BadCredentialsException("bad refresh token");

        dao.delete(refreshId);
        return generate(claims.get("email", String.class), toAuthorities(claims));
    }


    //delete all refresh tokens for this user (invalidate sessions).
    public void logout(String email) { dao.deleteAllForEmail(email); }

    // Internal helper: generate JWT access token + DB-backed refresh token.
    private TokenDto generate(String email, Collection<? extends GrantedAuthority> authorities){
        var now = new Date();
        var exp = Date.from(now.toInstant().plusSeconds(ttlSeconds));
        var jti = UUID.randomUUID().toString();// JWT ID for matching with refresh
        // Build + sign JWT
        var tokenStr = Jwts.builder()
                .setIssuer(issuer)
                .setSubject("react-example-api")
                .setAudience(issuer)
                .setExpiration(exp)
                .setNotBefore(now)
                .setIssuedAt(now)
                .setId(jti)
                .claim("email", email)
                .claim("authorities", authorities.stream().map(GrantedAuthority::getAuthority).toList())
                .signWith(key())
                .compact();

        // Create refresh token in DB
        var rt = new RefreshToken();
        rt.setId(UUID.randomUUID().toString());
        rt.setTokenId(jti);
        rt.setEmail(email);
        dao.save(rt);

        // Wrap into Token DTO
        var t = new TokenDto();
        t.setAccessToken(tokenStr);
        t.setRefreshTokenId(rt.getId());
        return t;
    }


    /** Lazily init signing key from secret string. */
    private SecretKey key(){
        if (key == null)
            key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return key;
    }

    /** Parser with expiration checks. */
    private JwtParser parser(){
        return Jwts.parserBuilder().setSigningKey(key()).requireAudience(issuer).build();
    }

    /** Convert "authorities" claim back into Spring GrantedAuthorities. */
    private Collection<? extends GrantedAuthority> toAuthorities(Claims c){
        @SuppressWarnings("unchecked")
        var roles = (List<String>) c.get("authorities");
        return roles.stream().map(SimpleGrantedAuthority::new).toList();
    }
}
