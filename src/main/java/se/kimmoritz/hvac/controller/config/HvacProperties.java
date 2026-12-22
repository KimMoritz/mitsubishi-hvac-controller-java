package se.kimmoritz.hvac.controller.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hvac")
public record HvacProperties(
        Ir ir,
        Security security
) {
    public record Ir(
            String mode,
            int gpioPin
    ) {
        public boolean usePigpio() {
            return "pigpio".equalsIgnoreCase(mode);
        }
    }

    public record Security(
            int maxFailedAttempts,
            int lockoutMinutes,
            int ipRateLimitPerMinute,
            boolean hstsEnabled,
            String adminUsername,
            String adminEmail,
            String adminPassword
    ) {}
}
