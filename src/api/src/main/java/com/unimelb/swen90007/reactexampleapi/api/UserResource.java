package com.unimelb.swen90007.reactexampleapi.api;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;
import com.unimelb.swen90007.reactexampleapi.model.User;
import com.unimelb.swen90007.reactexampleapi.model.UserDto;
import com.unimelb.swen90007.reactexampleapi.service.UserService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
/**
 * API resource for users (registration only for now).
 *
 * Supports:
 *   POST /users/register
 *
 */
@WebServlet(name = "users", urlPatterns = {"/users", "/users/*"})
public class UserResource extends HttpServlet {
    private UserService userService;
    private ObjectMapper mapper;

    @Override
    public void init() {
        this.userService = (UserService)
                getServletContext().getAttribute(UserContextListener.USER_SERVICE);
        this.mapper = (ObjectMapper)
                getServletContext().getAttribute(UserContextListener.MAPPER);

        if (userService == null) {
            throw new IllegalStateException("UserService not initialized in ServletContext");
        }
        if (mapper == null) {
            throw new IllegalStateException("ObjectMapper not initialized in ServletContext");
        }
    }

    // ====== registration ======
    // --- POST /users/register ---
    // Params (application/x-www-form-urlencoded):
    //   name=<string>
    //   email=<string>
    //   password=<string>
    //   role=RIDER|DRIVER
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        final String p = path(req);
        if (!"/register".equals(p)) {
            resp.sendError(404);
            return;
        }

        req.setCharacterEncoding("UTF-8");

        String name     = req.getParameter("name");
        String email    = req.getParameter("email");
        String password = req.getParameter("password");
        String roleStr  = req.getParameter("role");

        if (isBlank(name) || isBlank(email) || isBlank(password) || isBlank(roleStr)) {
            badRequest(resp, "name, email, password, role are required");
            return;
        }

        final Role role;
        try {
            role = Role.valueOf(roleStr.trim().toUpperCase(java.util.Locale.ROOT)); // RIDER / DRIVER
        } catch (IllegalArgumentException ex) {
            badRequest(resp, "role must be RIDER or DRIVER");
            return;
        }

        try {
            User created = userService.register(name.trim(), email.trim(), password, role);

            UserDto dto = UserDto.from(created);

            String location = req.getContextPath() + "/users/" + urlEncode(String.valueOf(created.getId()));
            resp.setStatus(HttpServletResponse.SC_CREATED);
            resp.setHeader("Location", location);
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), dto);
        } catch (DuplicateEmailException e) {
            conflict(resp, "Email already exists"); // 409
        } catch (DaoException e) {
            serverError(resp, "Registration failed"); // 500
        }
    }

    //  other HTTP  methods will implements later  /users/{id}、/users/login
    @Override protected void doGet   (HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }
    @Override protected void doPut   (HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }
    @Override protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }



    // ====== helpers ======
    private String path(HttpServletRequest req) {
        var pi = req.getPathInfo();
        return (pi == null) ? "" : pi;
    }
    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private String urlEncode(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private void badRequest(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }

    private void conflict(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(HttpServletResponse.SC_CONFLICT); // 409
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }

    private void serverError(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }

}
