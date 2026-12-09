package com.aicoach.controller;

import com.aicoach.dto.LoginRequest;
import com.aicoach.dto.MessageResponse;
import com.aicoach.dto.ProtectedResponse;
import com.aicoach.dto.RegisterRequest;
import com.aicoach.dto.UserEnvelope;
import com.aicoach.dto.UserResponse;
import com.aicoach.entity.User;
import com.aicoach.service.UserService;
import com.aicoach.service.UserService.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final boolean secureCookie;

    public AuthController(
            UserService userService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            SessionAuthenticationStrategy sessionAuthenticationStrategy,
            @Value("${server.servlet.session.cookie.secure:false}") boolean secureCookie) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/register")
    public ResponseEntity<UserEnvelope> register(@Valid @RequestBody RegisterRequest request) {
        User created = userService.register(request.username(), request.password());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UserEnvelope(new UserResponse(created.getId(), created.getUsername())));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.username(), request.password()));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            // Rotate session ID on authentication to prevent session fixation attacks.
            sessionAuthenticationStrategy.onAuthentication(authentication, httpRequest, httpResponse);
            securityContextRepository.saveContext(context, httpRequest, httpResponse);

            AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
            return ResponseEntity.ok(new UserEnvelope(
                    new UserResponse(principal.getId(), principal.getUsername())));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Invalid username or password"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout(
            HttpServletRequest request,
            HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();

        ResponseCookie expired = ResponseCookie.from("JSESSIONID", "")
                .httpOnly(true)
                .sameSite("Lax")
                .secure(secureCookie)
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());

        return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUser principal)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new MessageResponse("Not authenticated"));
        }
        return ResponseEntity.ok(new UserEnvelope(
                new UserResponse(principal.getId(), principal.getUsername())));
    }

    @GetMapping("/protected")
    public ResponseEntity<ProtectedResponse> protectedRoute(Authentication authentication) {
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        return ResponseEntity.ok(new ProtectedResponse(
                "This is a protected route",
                new UserResponse(principal.getId(), principal.getUsername())));
    }
}
