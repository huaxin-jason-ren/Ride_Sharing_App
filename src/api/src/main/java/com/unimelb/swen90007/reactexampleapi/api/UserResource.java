package com.unimelb.swen90007.reactexampleapi.api;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.model.Role;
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
 * All responses are JSON.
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
    // Params:
    //   body:  Timeslot { "name": "...", "email": "...", "password": "...", "role": "RIDER|DRIVER" }
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        final String p = path(req);
        if (!"/register".equals(p)) { resp.sendError(404); return; }

        RegisterRequest body;
        try {
            body = mapper.readValue(req.getInputStream(), RegisterRequest.class);
        } catch (IOException e) {
            badRequest(resp, "Invalid JSON body");
            return;
        }

        if (isBlank(body.name) || isBlank(body.email) || isBlank(body.password) || isBlank(body.role)) {
            badRequest(resp, "name, email, password, role are required");
            return;
        }

        final Role role;
        try {
            role = Role.valueOf(body.role.trim().toUpperCase()); // RIDER / DRIVER
        } catch (IllegalArgumentException ex) {
            badRequest(resp, "role must be RIDER or DRIVER");
            return;
        }

        try {
            User created = userService.register(body.name.trim(), body.email.trim(), body.password, role);
            UserDto dto = UserDto.from(created);

            // 201 + Location: /users/{id}
            String location = req.getContextPath() + "/users/" + urlEncode(String.valueOf(created.getId()));
            resp.setStatus(201);
            resp.setHeader("Location", location);
            resp.setContentType("application/json");
            mapper.writeValue(resp.getOutputStream(), dto);
        } catch (IllegalArgumentException e) {
            // if email already exists
            conflict(resp, e.getMessage());
        } catch (Exception e) {
            serverError(resp, "Registration failed");
        }
    }

    //
    //  other HTTP  methods will implements later  /users/{id}、/users/login
    @Override protected void doGet   (HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }
    @Override protected void doPut   (HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }
    @Override protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException { resp.sendError(405); }

    // ====== DTO ======
    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
        public String role; // "RIDER" | "DRIVER"
    }

    // ====== helpers ======
    private String path(HttpServletRequest req) {
        var pi = req.getPathInfo();
        return (pi == null) ? "" : pi;
    }
    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private String urlEncode(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private void badRequest(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(400);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }
    private void conflict(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(409);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }
    private void serverError(HttpServletResponse r, String msg) throws IOException {
        r.setStatus(500);
        r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), Map.of("error", msg));
    }
}
