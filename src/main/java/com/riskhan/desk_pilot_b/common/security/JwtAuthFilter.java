package com.riskhan.desk_pilot_b.common.security;

import com.riskhan.desk_pilot_b.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Logs the user in from the "Authorization: Bearer" header. Created in SecurityConfig, not a bean. */
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIX)) {
            try {
                JwtService.Subject subject = jwtService.parse(header.substring(PREFIX.length()));
                // The role is read on every request, so a role change works immediately.
                userRepository.findByIdAndTenantId(subject.userId(), subject.tenantId())
                        .map(user -> new CurrentUser(user.getId(), user.getTenantId(), user.getRole()))
                        .ifPresent(JwtAuthFilter::logIn);
            } catch (JwtException ex) {
                // Continue without a user; protected endpoints then answer 401.
                logger.debug("Rejected JWT: " + ex.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    private static void logIn(CurrentUser user) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role()));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(user, null, authorities));
        SecurityContextHolder.setContext(context);
    }
}
