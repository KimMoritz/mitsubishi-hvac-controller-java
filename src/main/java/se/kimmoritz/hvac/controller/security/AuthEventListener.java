package se.kimmoritz.hvac.controller.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import se.kimmoritz.hvac.controller.config.HvacProperties;
import se.kimmoritz.hvac.controller.repository.AppUserRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class AuthEventListener {
    private static final Logger LOG = LoggerFactory.getLogger(AuthEventListener.class);

    private final AppUserRepository userRepository;
    private final HvacProperties properties;

    public AuthEventListener(AppUserRepository userRepository, HvacProperties properties) {
        this.userRepository = userRepository;
        this.properties = properties;
    }

    @EventListener
    @Transactional
    public void onAuthenticationFailure(AbstractAuthenticationFailureEvent event) {
        String email = event.getAuthentication().getName();
        if (email == null || email.isBlank()) {
            return;
        }
        userRepository.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            int maxAttempts = Math.max(1, properties.security().maxFailedAttempts());
            if (attempts >= maxAttempts) {
                Instant lockUntil = Instant.now().plus(properties.security().lockoutMinutes(), ChronoUnit.MINUTES);
                user.setLockedUntil(lockUntil);
                LOG.warn("SECURITY account_locked email={} attempts={} lockedUntil={}", email, attempts, lockUntil);
            } else {
                LOG.warn("SECURITY login_failed email={} attempts={}", email, attempts);
            }
            userRepository.save(user);
        });
    }

    @EventListener
    @Transactional
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        String email = event.getAuthentication().getName();
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
                userRepository.save(user);
            }
            LOG.info("SECURITY login_success email={}", email);
        });
    }
}
