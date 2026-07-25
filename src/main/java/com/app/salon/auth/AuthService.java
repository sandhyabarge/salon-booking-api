package com.app.salon.auth;

import static com.app.salon.auth.AuthDtos.*;

import com.app.salon.common.ConflictException;
import com.app.salon.user.*;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;

    public AuthService(
            UserRepository users,
            PasswordEncoder passwords,
            AuthenticationManager authenticationManager,
            JwtService jwt) {
        this.users = users;
        this.passwords = passwords;
        this.authenticationManager = authenticationManager;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email))
            throw new ConflictException("Email is already registered");
        UserAccount user =
                users.save(
                        new UserAccount(
                                email,
                                passwords.encode(request.password()),
                                request.displayName().trim(),
                                request.role()));
        return response(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        return response(users.findByEmailIgnoreCase(email).orElseThrow());
    }

    private AuthResponse response(UserAccount user) {
        return new AuthResponse(
                jwt.create(user), "Bearer", jwt.expirationMs(), UserResponse.from(user));
    }
}
