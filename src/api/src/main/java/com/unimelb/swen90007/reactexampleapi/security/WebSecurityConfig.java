package com.unimelb.swen90007.reactexampleapi.security;

import com.unimelb.swen90007.reactexampleapi.dao.*;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.service.TokenService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity

public class WebSecurityConfig {
    private static final String PROPERTY_CORS_ORIGINS_UI = "cors.origins.ui";
    // Define which URL patterns require token authentication
    private static final RequestMatcher PROTECTED_URLS = new OrRequestMatcher(
            new AntPathRequestMatcher("/rider/**"),
            new AntPathRequestMatcher("/driver/**"),
            new AntPathRequestMatcher("/schedule/**")
    );


    // 1) PasswordEncoder
    // Use BCrypt for password hashing (same as registration)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 2) UserDetailsService
    // Loads user details from Postgres using PostgresUserDao
    // Login identifier is email (not username)
    @Bean
    public UserDetailsService userDetailsService(ConnectionProvider cp) {
        UserDao userDao = new PostgresUserDao(cp);


        return  email -> {

            try {
                // the system login name is email
                var opt = userDao.findByEmail( email);
                var u = opt.orElseThrow(() -> new UsernameNotFoundException("user not found"));

                var roles = switch (u.getRole()) {
                    case RIDER -> List.of("ROLE_RIDER");
                    case DRIVER -> List.of("ROLE_DRIVER");
                    default -> List.of();
                };
                return User
                        .withUsername(u.getEmail())
                        .password(u.getPasswordHash())
                        .authorities(roles.toArray(String[]::new))
                        .build();
            } catch (DaoException e) {
                throw new RuntimeException(e);
            }
        };
    }

    // 3) AuthenticationManager：
    // Bind UserDetailsService + PasswordEncoder into AuthenticationManager
    @Bean
    public AuthenticationManager authenticationManager(
            HttpSecurity http,
            UserDetailsService uds,
            PasswordEncoder enc
    ) throws Exception {
        var builder = http.getSharedObject(AuthenticationManagerBuilder.class);
        builder.userDetailsService(uds).passwordEncoder(enc);
        return builder.build();
    }

    // 4) TokenService
    // Handles JWT issue/validation/refresh

    @Bean
    public TokenService tokenService(RefreshTokenDao dao) {
        String issuer = System.getProperty("jwt.issuer","8am-express-dev");
        long ttl = Long.parseLong(System.getProperty("jwt.timeToLive.seconds","600"));//10min to refresh
        String secret = System.getProperty("jwt.secret","8am-express-secret-8am-express-secret!!!!!!");
        return new TokenService(dao, issuer, ttl, secret);
    }

    // 5) FilterChain：
    // - Stateless (no session)
    // - Custom TokenAuthenticationFilter in front of request processing
    // - Permit /users/register /auth/**
    // - Restrict /rider/** and /driver/** by role
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationEntryPoint authenticationEntryPoint,
                                                   TokenAuthenticationFilter tokenAuthenticationFilter) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(authenticationEntryPoint, PROTECTED_URLS))
                .addFilterBefore(tokenAuthenticationFilter, AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/auth/**", "/users/register").permitAll()
                        .requestMatchers("/rider/**").hasRole("RIDER")
                        .requestMatchers("/driver/**").hasRole("DRIVER")
                        .anyRequest().authenticated()
                )
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .build();
    }

    // DAO + Connection beans

    @Bean
    public RefreshTokenDao refreshTokenDao(ConnectionProvider cp) {
        return new PostgresRefreshTokenDao(cp, "app");
    }
    @Bean
    public ConnectionProvider connectionProvider() {
        String url  = System.getProperty("jdbc.uri",      System.getenv().getOrDefault("JDBC_URI", ""));
        String user = System.getProperty("jdbc.username", System.getenv().getOrDefault("JDBC_USERNAME", ""));
        String pass = System.getProperty("jdbc.password", System.getenv().getOrDefault("JDBC_PASSWORD", ""));

        ConnectionProvider cp = new ConnectionProvider(url, user, pass);
        cp.init();
        return cp;
    }
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        var cfg = new org.springframework.web.cors.CorsConfiguration();
        cfg.setAllowedOrigins(Arrays.asList(System.getProperty(PROPERTY_CORS_ORIGINS_UI)));
        cfg.setAllowedMethods(Arrays.asList("GET","POST","PUT","DELETE","OPTIONS"));
        cfg.setAllowedHeaders(Arrays.asList("*"));
        cfg.setAllowCredentials(true);
        var src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cfg);
        return src;
    }
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Unauthorized\"}");
        };
    }
    @Bean
    public TokenAuthenticationFilter tokenAuthenticationFilter(TokenService ts,
                                                               UserDetailsService uds) {
        return new TokenAuthenticationFilter(PROTECTED_URLS, ts, uds);
    }


}
