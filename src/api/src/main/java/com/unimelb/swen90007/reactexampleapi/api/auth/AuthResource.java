package com.unimelb.swen90007.reactexampleapi.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.service.TokenService;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

/**
 * AuthResource
 *
 * Servlet that exposes authentication-related API endpoints.
 *
 * Supported endpoints:
 *   - POST   /auth/login
 *   - POST   /auth/logout
 *   - POST    /auth/refresh
 *
 * Responsibilities:
 *   - Handle login requests (authenticate user, issue tokens, set refresh cookie)
 *   - Handle logout requests (invalidate refresh tokens, clear cookie)
 *   - Handle token refresh requests (exchange refresh token for new access token)
 */

@WebServlet(name = "auth", urlPatterns = {"/auth/*"})
public class AuthResource extends BaseResource {
    private  UserService userService;

    private TokenService tokenService;
    private AuthenticationManager authenticationManager;

    // Cookie/system property keys
    private static final String COOKIE_REFRESH = "refreshToken";
    private static final String COOKIES_TTL     = "cookies.timeToLive.seconds";
    private static final String COOKIES_DOMAIN  = "cookies.domain";
    private static final String COOKIES_SECURE  = "cookies.secure";

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);

        Object ts = getServletContext().getAttribute(AuthContextListener.TOKEN_SERVICE);
        if (!(ts instanceof TokenService)) {
            throw new IllegalStateException("TokenService not found in ServletContext");
        }
        this.tokenService = (TokenService) ts;
        this.userService = (UserService) getServletContext().getAttribute(AuthContextListener.USER_SERVICE);


        WebApplicationContext ctx =
                WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        this.authenticationManager = ctx.getBean(AuthenticationManager.class);
    }

    // ====== Authentication API ======


    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        final String p = path(req);

        switch (p) {
            // --- POST /auth/login ---
            // Params (application/x-www-form-urlencoded):
            //   email=<string>
            //   password=<string>
            // Response (application/json):
            //   { "accessToken": "...", "refreshTokenId": "..." }
            case "/login" -> handleLogin(req, resp);
            // --- POST /auth/logout ---
            // Params (headers + cookies):
            //   Header:
            //     Authorization: Bearer <accessToken>   // required, valid JWT
            //   Cookie:
            //     refreshToken=<refreshTokenId>         // optional, HttpOnly cookie
            // Response:
            //   204 No Content
            //     - Clears the HttpOnly refreshToken cookie
            //   401 Unauthorized
            //     - Missing Authorization header
            //     - Invalid or expired access token
            case "/logout" -> handleLogout(req, resp);
            // --- POST /auth/refresh ---
            // Params:
            //   Body (application/x-www-form-urlencoded):
            //     accessToken=<string>                  // required, expired or soon-to-expire JWT
            //   Cookie:
            //     refreshToken=<refreshTokenId>         // required, HttpOnly cookie set on login
            // Response (application/json):
            //   {
            //     "accessToken": "<new JWT access token>",
            //     "refreshTokenId": "<new refresh token id>"
            //   }
            case "/refresh" -> handleRefresh(req, resp); // ← add this line
            default -> notFound(resp);
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String authz = req.getHeader("Authorization");
        if (authz == null || !authz.startsWith("Bearer ")) {
            // no access token
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("{\"error\":\"Missing or invalid Authorization header\"}");
            return;
        }

        try {
            var auth = tokenService.readToken(authz.substring("Bearer ".length()));
            var email = (String) auth.getPrincipal();
            tokenService.logout(email); // delete user‘s all refresh
        } catch (AuthenticationException e) {
            // access token invalid
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json");
            resp.getWriter().write("{\"error\":\"Invalid or expired access token\"}");
            return;
        }

        // only access token valid will response 204
        clearRefreshCookie(resp, req.getContextPath());
        resp.setStatus(204);
    }



    /* ========== helpers for login/refresh ========== */

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (isBlank(email) || isBlank(password)) {
            badRequest(resp, "email and password are required");
            return;
        }


        try {
            var auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password));
            var user = (UserDetails) auth.getPrincipal();

            // kill all existing refresh sessions for this user (optional)
            tokenService.logout(email);

            var token = tokenService.createToken(user);


            String name;
            String role;
            try {
                var userOpt = userService.findByEmail(email);
                if (userOpt.isPresent()) {
                    var dbUser = userOpt.get();
                    name = dbUser.getName();
                    role = dbUser.getRole().name(); // "RIDER" / "DRIVER"
                } else {
                    // fallback
                    name = email;
                    role = null;
                }
            } catch (DaoException e) {
                log("findByEmail failed", e);
                name = email;
                role = null;
            }





            addRefreshCookie(resp, token.getRefreshTokenId(), req.getContextPath());


            writeJson(resp, 200, java.util.Map.of(
                    "accessToken",     token.getAccessToken(),
                    "refreshTokenId",  token.getRefreshTokenId(),
                    "email",           email,
                    "role",            role,   // "RIDER" | "DRIVER"
                    "name",            name
            ));
        } catch (AuthenticationException ex) {
            unauthorized(resp, "Unauthorized");
        }

    }


    private void handleRefresh(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        if (req.getContentType() == null
                || !req.getContentType().startsWith("application/x-www-form-urlencoded")) {
            badRequest(resp, "Content-Type must be application/x-www-form-urlencoded");
            return;
        }

        String accessToken = req.getParameter("accessToken");
        if (isBlank(accessToken)) {
            badRequest(resp, "accessToken is required");
            return;
        }

        var refreshIdOpt = readRefreshCookie(req);
        if (refreshIdOpt.isEmpty()) {
            badRequest(resp, "refreshToken cookie is required");
            return;
        }

        try {
            var token = tokenService.refresh(accessToken, refreshIdOpt.get());
            addRefreshCookie(resp, token.getRefreshTokenId(), req.getContextPath());
            writeJson(resp, 200, token);
        } catch (org.springframework.security.core.AuthenticationException e) {
            unauthorized(resp, e.getMessage());
        }
    }



    /* ========== cookie helpers ========== */
    private void addRefreshCookie(HttpServletResponse resp, String refreshId, String ctxPath) {
        Cookie c = new Cookie(COOKIE_REFRESH, refreshId);
        c.setHttpOnly(true);
        c.setPath(ctxPath + "/auth");
        int ttl = Integer.parseInt(System.getProperty(COOKIES_TTL, "360000"));
        c.setMaxAge(ttl);
        c.setSecure(Boolean.parseBoolean(System.getProperty(COOKIES_SECURE, "false")));
        c.setDomain(System.getProperty(COOKIES_DOMAIN, "localhost"));
        resp.addCookie(c);
    }

    private void clearRefreshCookie(HttpServletResponse resp, String ctxPath) {
        Cookie c = new Cookie(COOKIE_REFRESH, "");
        c.setHttpOnly(true);
        c.setPath(ctxPath + "/auth");
        c.setMaxAge(0);
        resp.addCookie(c);
    }

    private Optional<String> readRefreshCookie(HttpServletRequest req) {
        if (req.getCookies() == null) return Optional.empty();
        return Arrays.stream(req.getCookies())
                .filter(c -> COOKIE_REFRESH.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private String text(JsonNode n, String field) { return n.hasNonNull(field) ? n.get(field).asText() : null; }
}
