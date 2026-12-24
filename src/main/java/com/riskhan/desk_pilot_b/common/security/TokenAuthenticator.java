package com.riskhan.desk_pilot_b.common.security;

import com.riskhan.desk_pilot_b.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/** Turns an "Authorization" header into the logged-in user, for HTTP requests and for the WebSocket. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenAuthenticator {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    /** Empty if the header is missing or the token is not valid. */
    public Optional<Authentication> authenticate(String header) {
        if (header == null || !header.startsWith(PREFIX)) {
            return Optional.empty();
        }
        try {
            JwtService.Subject subject = jwtService.parse(header.substring(PREFIX.length()));
            // The role is read every time, so a role change works immediately.
            return userRepository.findByIdAndTenantId(subject.userId(), subject.tenantId())
                    .map(user -> new UsernamePasswordAuthenticationToken(
                            new CurrentUser(user.getId(), user.getTenantId(), user.getRole()),
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))));
        } catch (JwtException ex) {
            log.debug("Rejected JWT: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
