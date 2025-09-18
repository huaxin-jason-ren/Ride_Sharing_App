package com.unimelb.swen90007.reactexampleapi.api;



import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;

import com.unimelb.swen90007.reactexampleapi.model.UserDto;
import com.unimelb.swen90007.reactexampleapi.service.UserService;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;


/**
 * API resource for users registration only
 *
 * Supports:
 *   POST /users/register
 *
 */



@WebServlet(name = "users", urlPatterns = {"/users", "/users/*"})
public class UserResource extends BaseResource {
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.userService = (UserService) getServletContext().getAttribute(UserContextListener.USER_SERVICE);
        if (userService == null) {
            throw new IllegalStateException("UserService not initialized in ServletContext");
        }
    }
    // ====== registration ======
    // --- POST /users/register ---
    // Params (application/x-www-form-urlencoded):
    //   name=<string>
    //   email=<string>
    //   password=<string>
    //   role=RIDER|DRIVER

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"/register".equals(path(req))) { notFound(resp); return; }

        req.setCharacterEncoding("UTF-8");
        var name = req.getParameter("name");
        var email = req.getParameter("email");
        var password = req.getParameter("password");
        var roleStr = req.getParameter("role");

        if (isBlank(name) || isBlank(email) || isBlank(password) || isBlank(roleStr)) {
            badRequest(resp, "name, email, password, role are required"); return;
        }

        final Role role;
        try { role = Role.valueOf(roleStr.trim().toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException ex) { badRequest(resp, "role must be RIDER or DRIVER"); return; }

        try {
            var created = userService.register(name.trim(), email.trim(), password, role);
            var dto = UserDto.from(created);
            resp.setHeader("Location", req.getContextPath()+"/users/"+URLEncoder.encode(String.valueOf(created.getId()), StandardCharsets.UTF_8));
            writeJson(resp, 201, dto);
        } catch (DuplicateEmailException e) {
            conflict(resp, "Email already exists");
        } catch (DaoException e) {
            serverError(resp, "Registration failed");
        }
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
