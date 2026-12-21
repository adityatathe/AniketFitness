package com.aniket.aniketfitness.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Bridges session-based authentication attributes (AUTH_USER_ID / AUTH_ROLE)
 * into Spring Security's SecurityContext so central URL authorization rules apply
 * uniformly across OTP, OAuth2, and API requests.
 */
public class SessionAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object uid = session.getAttribute("AUTH_USER_ID");
            Object roleObj = session.getAttribute("AUTH_ROLE");
            if (uid instanceof String userId && !userId.isBlank() && roleObj instanceof String roleStr && !roleStr.isBlank()) {
                String normalizedRole = roleStr.trim().toUpperCase(Locale.ENGLISH);
                var auth = new UsernamePasswordAuthenticationToken(
                        userId,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + normalizedRole))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }
}
