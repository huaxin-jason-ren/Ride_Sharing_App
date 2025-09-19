package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.IOException;
import java.util.Map;

public abstract class BaseResource extends HttpServlet {
    protected ObjectMapper mapper;
    protected static final String MAPPER_KEY = "mapper";

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        Object m = getServletContext().getAttribute(MAPPER_KEY);
        if (m instanceof ObjectMapper om) {
            this.mapper = om;
        } else {
            // safe fallback so we never NPE
            ObjectMapper fallback = new ObjectMapper()
                    .registerModule(new JavaTimeModule());
            fallback.setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
            fallback.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
            this.mapper = fallback;
        }
    }

    protected String path(HttpServletRequest req) {
        var pi = req.getPathInfo(); return (pi == null) ? "" : pi;
    }

    protected Integer debugId(HttpServletRequest req, String header) {
        String h = req.getHeader(header);
        try { return (h == null || h.isBlank()) ? null : Integer.parseInt(h); }
        catch (NumberFormatException e) { return null; }
    }

    protected void writeJson(HttpServletResponse r, int code, Object body) throws IOException {
        r.setStatus(code); r.setContentType("application/json");
        mapper.writeValue(r.getOutputStream(), body);
    }
    protected String currentEmail() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        Object p = auth.getPrincipal();
        return (p instanceof UserDetails u) ? u.getUsername() : null;
    }

    protected void badRequest(HttpServletResponse r, String msg) throws IOException { writeJson(r, 400, Map.of("error", msg)); }
    protected void notFound(HttpServletResponse r) throws IOException { writeJson(r, 404, Map.of("error", "Not found")); }
    protected void unauthorized(HttpServletResponse r, String why) throws IOException { writeJson(r, 401, Map.of("error","Unauthorized","detail",why)); }
    protected void forbidden(HttpServletResponse r, String why) throws IOException {writeJson(r, 403, Map.of("error", "Forbidden", "detail", why));}
    protected void conflict(HttpServletResponse r, String msg) throws IOException { writeJson(r, 409, Map.of("error", msg)); }
    protected void methodNotAllowed(HttpServletResponse r) throws IOException { r.setHeader("Allow","GET, POST"); writeJson(r, 405, Map.of("error","Method not allowed")); }
    protected void serverError(HttpServletResponse r, String msg) throws IOException { writeJson(r, 500, Map.of("error", msg)); }
}