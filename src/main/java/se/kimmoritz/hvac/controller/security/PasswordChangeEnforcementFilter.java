package se.kimmoritz.hvac.controller.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import se.kimmoritz.hvac.controller.model.AppUser;
import se.kimmoritz.hvac.controller.repository.AppUserRepository;

import java.io.IOException;
import java.util.Set;

/**
 * Forces users flagged with {@code mustChangePassword=true} (e.g. bootstrap admin with generated password)
 * to change their password before accessing HVAC controls or user management.
 */
public class PasswordChangeEnforcementFilter extends OncePerRequestFilter {
    private static final Set<String> ALLOWED_PATHS = Set.of(
            "/reset-password", "/logout", "/css/main.css", "/actuator/health"
    );

    private final AppUserRepository userRepository;

    public PasswordChangeEnforcementFilter(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getServletPath();
        if (!ALLOWED_PATHS.contains(path) && !path.startsWith("/css/")) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
                boolean mustChange = userRepository.findByEmailIgnoreCase(auth.getName())
                        .map(AppUser::isMustChangePassword)
                        .orElse(false);
                if (mustChange) {
                    response.sendRedirect(request.getContextPath() + "/reset-password?required=true");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
