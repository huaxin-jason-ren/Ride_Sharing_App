package com.unimelb.swen90007.reactexampleapi.api.auth;

import com.unimelb.swen90007.reactexampleapi.api.BaseResource;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.TokenServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.InvalidParameterException;
import com.unimelb.swen90007.reactexampleapi.service.TokenService;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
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

        Object ts = getServletContext().getAttribute(TokenServiceContextListener.TOKEN_SERVICE);
        if (!(ts instanceof TokenService)) {
            throw new IllegalStateException("TokenService not found in ServletContext");
        }
        this.tokenService = (TokenService) ts;
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        if (userService == null) {
            throw new IllegalStateException("UserService not found in ServletContext");
        }

        WebApplicationContext ctx =
                WebApplicationContextUtils.getRequiredWebApplicationContext(getServletContext());
        this.authenticationManager = ctx.getBean(AuthenticationManager.class);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        final String p = path(req);

        switch (p) {
            case "/login" -> handleLogin(req, resp);
            case "/refresh" -> handleRefresh(req, resp); 
            case "/logout" -> handleLogout(req, resp);
            default -> notFound(resp);
        }
    }

    // --- POST /auth/login ---
    // Params (application/x-www-form-urlencoded):
    //   email=<string>
    //   password=<string>
    // Response (application/json):
    //   { "accessToken": "...", "refreshTokenId": "...", "email": "...", "role": "...", "name": "..." }
    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            req.setCharacterEncoding("UTF-8");
            String email = StringUtil.safeTrim(req.getParameter("email"));
            String password = StringUtil.safeTrim(req.getParameter("password"));

            if (StringUtil.isBlank(email)) {
                throw new InvalidParameterException("email is required");
            }
            if (StringUtil.isBlank(password)) {
                throw new InvalidParameterException("password is required");
            }

            var authToken = new UsernamePasswordAuthenticationToken(email, password);
            var auth = authenticationManager.authenticate(authToken);
            var userDetails = (UserDetails) auth.getPrincipal();
            var user = userService.findByEmail(email);

            // kill all existing refresh sessions for this user (optional)
            tokenService.logout(email);

            var token = tokenService.createToken(userDetails);
            addRefreshCookie(resp, token.getRefreshTokenId(), req.getContextPath());

            writeJson(resp, 200, java.util.Map.of(
                    "accessToken",     token.getAccessToken(),
                    "refreshTokenId",  token.getRefreshTokenId(),
                    "email",           email,
                    "role",            user.getRole().name(),
                    "name",            user.getName()
            ));
        } catch (AuthenticationException ex) {
            unauthorized(resp, "Unauthorized");
        } catch (InvalidParameterException e) {
            badRequest(resp, e.getMessage());
        } catch (UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Login failed");
        } 
    }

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
    private void handleRefresh(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            req.setCharacterEncoding("UTF-8");
            String accessToken = StringUtil.safeTrim(req.getParameter("accessToken"));
            if (StringUtil.isBlank(accessToken)) {
                throw new InvalidParameterException("accessToken is required");
            }

            var refreshIdOpt = readRefreshCookie(req);
            if (refreshIdOpt.isEmpty()) {
                throw new InvalidParameterException("refreshToken cookie is required");
            }
        
            var token = tokenService.refresh(accessToken, refreshIdOpt.get());
            addRefreshCookie(resp, token.getRefreshTokenId(), req.getContextPath());
            
            writeJson(resp, 200, token);
        } catch (AuthenticationException e) {
            unauthorized(resp, e.getMessage());
        } catch (InvalidParameterException e) {
            badRequest(resp, e.getMessage());
        }
    }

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

    /* ========== cookie helpers ========== */
    private void addRefreshCookie(HttpServletResponse resp, String refreshId, String ctxPath) {
        int ttl = Integer.parseInt(System.getProperty(COOKIES_TTL, "360000"));
        boolean secure = Boolean.parseBoolean(System.getProperty(COOKIES_SECURE, "false")); // render: true, local: false
        String domain = System.getProperty(COOKIES_DOMAIN, "");

        StringBuilder cookie = new StringBuilder()
                .append(COOKIE_REFRESH).append("=").append(refreshId)
                .append("; Max-Age=").append(ttl)
                .append("; Path=").append(ctxPath).append("/auth")
                .append("; HttpOnly");

        if (!domain.isBlank()) {
            cookie.append("; Domain=").append(domain);
        }
        if (secure) cookie.append("; Secure");
        cookie.append("; SameSite=").append(secure ? "None" : "Lax");

        resp.addHeader("Set-Cookie", cookie.toString());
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
}
