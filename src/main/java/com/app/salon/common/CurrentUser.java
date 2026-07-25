package com.app.salon.common;

import com.app.salon.user.*;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {
    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public UserAccount require(Authentication auth) {
        if (auth == null) throw new ForbiddenException("Authentication is required");
        return users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ForbiddenException("Authenticated user no longer exists"));
    }
}
