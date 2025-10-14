package com.unimelb.swen90007.reactexampleapi.api;

import com.unimelb.swen90007.reactexampleapi.api.context_listener.UserServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.context_listener.WalletServiceContextListener;
import com.unimelb.swen90007.reactexampleapi.api.exception.ForbiddenException;
import com.unimelb.swen90007.reactexampleapi.api.exception.InvalidParameterException;
import com.unimelb.swen90007.reactexampleapi.api.exception.UnauthorizedException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.Rider;
import com.unimelb.swen90007.reactexampleapi.model.Wallet;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;
import com.unimelb.swen90007.reactexampleapi.util.StringUtil;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Wallet operations API.
 * Handles wallet viewing and updating for riders and drivers.
 *
 * Base path: /driver/wallet/* and /rider/wallet/*
 */
@WebServlet(name = "wallet", urlPatterns = {"/driver/wallet", "/driver/wallet/*", "/rider/wallet", "/rider/wallet/*"})
public class WalletResource extends BaseResource {
    private WalletService walletService;
    private UserService userService;

    @Override
    public void init(ServletConfig config) throws ServletException {
        super.init(config);
        this.walletService = (WalletService) getServletContext().getAttribute(WalletServiceContextListener.WALLET_SERVICE);
        this.userService = (UserService) getServletContext().getAttribute(UserServiceContextListener.USER_SERVICE);
        if (walletService == null) throw new ServletException("WalletService not initialized");
        if (userService == null) throw new ServletException("UserService not initialized");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = path(req);
        String requestURI = req.getRequestURI();
        
        if (requestURI.contains("/driver/wallet")) {
            handleGetDriverWallet(req, resp);
        } else if (requestURI.contains("/rider/wallet")) {
            handleGetRiderWallet(req, resp);
        } else {
            notFound(resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = path(req);
        String requestURI = req.getRequestURI();
        
        if (requestURI.contains("/rider/wallet/credit")) {
            handleCreditRiderWallet(req, resp);
        } else {
            notFound(resp);
        }
    }

    /**
     * GET /rider/wallet
     *
     * Description:
     *   Returns the current rider's wallet balance.
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = RIDER.
     *
     * 200 Response JSON:
     *   {
     *     "userId": 123,
     *     "balanceCents": 100000,
     *     "version": 1
     *   }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 500: { "error": "Get wallet failed" }
     */
    private void handleGetRiderWallet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Rider rider = getCurrentRiderOrFail(resp);
            Wallet wallet = walletService.getWallet(rider.getId());
            writeJson(resp, 200, wallet);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Get wallet failed");
        }
    }

    /**
     * GET /driver/wallet
     *
     * Description:
     *   Returns the current driver's wallet balance.
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = DRIVER.
     *
     * 200 Response JSON:
     *   {
     *     "userId": 456,
     *     "balanceCents": 50000,
     *     "version": 1
     *   }
     *
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires DRIVER role" }
     * 500: { "error": "Get wallet failed" }
     */
    private void handleGetDriverWallet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Driver driver = getCurrentDriverOrFail(resp);
            Wallet wallet = walletService.getWallet(driver.getId());
            writeJson(resp, 200, wallet);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Get wallet failed");
        }
    }

    /**
     * POST /rider/wallet/credit
     *
     * Description:
     *   Credits an amount to the current rider's wallet.
     *   Only riders can credit their wallet - drivers cannot.
     * Authentication:
     *   Requires a valid JWT access token in the Authorization header.
     *   The authenticated user must have role = RIDER.
     *
     * Form params:
     *   - amountCents: integer (amount to credit in cents)
     *
     * 200 Response JSON:
     *   {
     *     "userId": 123,
     *     "balanceCents": 150000,
     *     "version": 2
     *   }
     *
     * 400: { "error": "Bad Request", "detail": "Invalid amount" }
     * 401: { "error": "Unauthorized", "detail": "Missing/invalid access token" }
     * 403: { "error": "Forbidden", "detail": "Requires RIDER role" }
     * 500: { "error": "Credit wallet failed" }
     */
    private void handleCreditRiderWallet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            req.setCharacterEncoding("UTF-8");
            Rider rider = getCurrentRiderOrFail(resp);
            
            String amountStr = StringUtil.safeTrim(req.getParameter("amountCents"));
            if (StringUtil.isBlank(amountStr)) {
                throw new InvalidParameterException("amountCents is required");
            }
            
            int amountCents;
            try {
                amountCents = Integer.parseInt(amountStr);
            } catch (NumberFormatException e) {
                throw new InvalidParameterException("amountCents must be a valid integer");
            }
            
            if (amountCents <= 0) {
                throw new InvalidParameterException("amountCents must be positive");
            }
            
            Wallet wallet = walletService.creditWallet(rider.getId(), amountCents);
            writeJson(resp, 200, wallet);
        } catch (UnauthorizedException e) {
            unauthorized(resp, e.getMessage());
        } catch (ForbiddenException | UserNotFoundException e) {
            forbidden(resp, e.getMessage());
        } catch (InvalidParameterException e) {
            badRequest(resp, e.getMessage());
        } catch (InternalServiceException e) {
            serverError(resp, "Credit wallet failed");
        }
    }

    private Rider getCurrentRiderOrFail(HttpServletResponse resp) throws ForbiddenException, UnauthorizedException, InternalServiceException, UserNotFoundException {
        String email = currentEmail();
        if (StringUtil.isBlank(email)) {
            throw new UnauthorizedException("Missing or invalid access token");
        }
        return userService.findRiderByEmail(email);
    }

    private Driver getCurrentDriverOrFail(HttpServletResponse resp) throws ForbiddenException, UnauthorizedException, InternalServiceException, UserNotFoundException {
        String email = currentEmail();
        if (StringUtil.isBlank(email)) {
            throw new UnauthorizedException("Missing or invalid access token");
        }
        return userService.findDriverByEmail(email);
    }
}
