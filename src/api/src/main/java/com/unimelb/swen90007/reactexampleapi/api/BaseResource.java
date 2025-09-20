package com.unimelb.swen90007.reactexampleapi.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.ObjectMapperContextListener;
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

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.mapper = (ObjectMapper) getServletContext().getAttribute(ObjectMapperContextListener.MAPPER);
        if (this.mapper == null) {
            throw new ServletException("ObjectMapper not found");
        }
    }

    protected String path(HttpServletRequest req) {
        var pi = req.getPathInfo(); return (pi == null) ? "" : pi;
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

    protected void badRequest(HttpServletResponse r, String msg) throws IOException { 
        writeJson(r, 400, Map.of("error", msg)); 
    }

    protected void notFound(HttpServletResponse r) throws IOException { 
        writeJson(r, 404, Map.of("error", "Not found")); 
    }

    protected void unauthorized(HttpServletResponse r, String why) throws IOException { 
        writeJson(r, 401, Map.of("error","Unauthorized","detail", why));
    }

    protected void forbidden(HttpServletResponse r, String why) throws IOException {
        writeJson(r, 403, Map.of("error", "Forbidden", "detail", why));
    }

    protected void conflict(HttpServletResponse r, String msg) throws IOException { 
        writeJson(r, 409, Map.of("error", msg)); 
    }

    protected void methodNotAllowed(HttpServletResponse r) throws IOException { 
        r.setHeader("Allow","GET, POST");
         writeJson(r, 405, Map.of("error","Method not allowed")); 
    }

    protected void serverError(HttpServletResponse r, String msg) throws IOException { 
        writeJson(r, 500, Map.of("error", msg)); 
    }
}