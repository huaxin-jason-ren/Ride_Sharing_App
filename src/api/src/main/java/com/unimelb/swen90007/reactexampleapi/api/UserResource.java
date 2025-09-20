package com.unimelb.swen90007.reactexampleapi.api;

import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.InvalidParameterException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserRoleException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
import com.unimelb.swen90007.reactexampleapi.model.User;

@WebServlet(name = "users", urlPatterns = {"/users", "/users/*"})
public class UserResource extends BaseResource {
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        if (userService == null) {
            throw new IllegalStateException("UserService not initialized in ServletContext");
        }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        switch (path(req)) {
            case "/register" -> handleRegister(req, resp);
            default -> notFound(resp);
        }
    }

    // ====== registration ======
    // --- POST /users/register ---
    // Params (application/x-www-form-urlencoded):
    //   name=<string>
    //   email=<string>
    //   password=<string>
    //   role=RIDER|DRIVER
    // Response:
    //   201 if registration is successful
    //   400 if parameters are missing or invalid
    //   409 if email already exists
    //   500 Internal Server Error

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            req.setCharacterEncoding("UTF-8");
            var name = StringUtil.safeTrim(req.getParameter("name"));
            var email = StringUtil.safeTrim(req.getParameter("email"));
            var password = StringUtil.safeTrim(req.getParameter("password"));
            var roleStr = StringUtil.safeTrim(req.getParameter("role"));

            if (StringUtil.isBlank(name)) {
                throw new InvalidParameterException("name is required");
            }
            if (StringUtil.isBlank(email)) {
                throw new InvalidParameterException("email is required");
            }
            if (StringUtil.isBlank(password)) {
                throw new InvalidParameterException("password is required");
            }
            if (StringUtil.isBlank(roleStr)) {
                throw new InvalidParameterException("role is required");
            }
        
            final Role role = User.roleFromString(roleStr);

            userService.register(name, email, password, role);
            writeJson(resp, 201, null);
        } catch (DuplicateEmailException e) {
            conflict(resp, "Email already exists");
        } catch (InvalidParameterException | InvalidUserRoleException | InvalidUserException e) {
            badRequest(resp, "Invalid user information: " + e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Registration failed: " + e.getMessage());
        }
    }
}
