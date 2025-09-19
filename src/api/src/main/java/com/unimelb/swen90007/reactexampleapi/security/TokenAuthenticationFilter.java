package com.unimelb.swen90007.reactexampleapi.security;

import com.unimelb.swen90007.reactexampleapi.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;

//Custom JWT authentication filter that integrates with Spring Security.
public class TokenAuthenticationFilter extends OncePerRequestFilter {
    // Regex pattern for parsing "Authorization: Bearer <token>"
    private static final Pattern BEARER = Pattern.compile("^Bearer (.+)$");
    // RequestMatcher: determines which paths require authentication
    private final RequestMatcher requiresAuth;
    // Token service: validates JWT and builds Authentication object
    private final TokenService tokenService;
    private final UserDetailsService userDetailsService;

    public TokenAuthenticationFilter(RequestMatcher requiresAuth, TokenService tokenService,UserDetailsService userDetailsService) {
        this.requiresAuth = requiresAuth;
        this.tokenService = tokenService;
        this.userDetailsService = userDetailsService;
    }
    /**
     * Core filter logic:
     * - Only applies to requests matching requiresAuth.
     * - Looks for Authorization header, parses Bearer token.
     * - If valid, sets Authentication into SecurityContext.
     * - If invalid, sends 401 response.
     */

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        if (!requiresAuth.matches(req)) {
            chain.doFilter(req, resp);
            return;
        }

        try {
            var header = Optional.ofNullable(req.getHeader("Authorization"))
                    .orElseThrow(() -> new BadCredentialsException("Authorization header is required"));
            var m = BEARER.matcher(header);
            if (!m.find()) throw new BadCredentialsException("invalid Authorization header");

            var auth = tokenService.readToken(m.group(1));
            Object principal = auth.getPrincipal();
            UsernamePasswordAuthenticationToken finalAuth;
            if (principal instanceof String email) {
                UserDetails ud = userDetailsService.loadUserByUsername(email);
                finalAuth = new UsernamePasswordAuthenticationToken(
                        ud, null, ud.getAuthorities());
            } else if (principal instanceof UserDetails ud) {
                finalAuth = new UsernamePasswordAuthenticationToken(
                        ud, null, ud.getAuthorities());
            } else {
                throw new BadCredentialsException("Unsupported principal type");
            }
            SecurityContextHolder.clearContext();
            SecurityContextHolder.getContext().setAuthentication(finalAuth);
            chain.doFilter(req, resp);
        } catch (org.springframework.security.authentication.CredentialsExpiredException e) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("{\"error\":\"Unauthorized\",\"detail\":\"token expired\"}");
        } catch (BadCredentialsException e) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("{\"error\":\"Unauthorized\",\"detail\":\"bad token\"}");
        }
    }

}

