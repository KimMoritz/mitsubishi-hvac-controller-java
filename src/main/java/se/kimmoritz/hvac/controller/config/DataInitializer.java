package se.kimmoritz.hvac.controller.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import se.kimmoritz.hvac.controller.model.AppUser;
import se.kimmoritz.hvac.controller.model.HvacSetting;
import se.kimmoritz.hvac.controller.model.PowerState;
import se.kimmoritz.hvac.controller.repository.AppUserRepository;
import se.kimmoritz.hvac.controller.repository.HvacSettingRepository;
import se.kimmoritz.hvac.controller.repository.PowerStateRepository;
import se.kimmoritz.hvac.controller.service.HvacService;

import java.security.SecureRandom;

@Component
public class DataInitializer implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*-_";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppUserRepository userRepository;
    private final HvacSettingRepository settingRepository;
    private final PowerStateRepository powerRepository;
    private final PasswordEncoder passwordEncoder;
    private final HvacProperties properties;

    public DataInitializer(
            AppUserRepository userRepository,
            HvacSettingRepository settingRepository,
            PowerStateRepository powerRepository,
            PasswordEncoder passwordEncoder,
            HvacProperties properties
    ) {
        this.userRepository = userRepository;
        this.settingRepository = settingRepository;
        this.powerRepository = powerRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (settingRepository.count() == 0) {
            settingRepository.save(new HvacSetting(
                    HvacService.KEY_DEFAULT, 21, "Speed2", "Hot", "Middle", "Middle"
            ));
            LOG.info("Initialized default HVAC settings (21C, Speed2, Hot, Middle/Middle)");
        }

        if (powerRepository.count() == 0) {
            powerRepository.save(new PowerState(0, false));
            LOG.info("Initialized default HVAC power state (OFF)");
        }

        if (userRepository.count() == 0) {
            HvacProperties.Security sec = properties.security();
            String username = (sec.adminUsername() == null || sec.adminUsername().isBlank()) ? "admin" : sec.adminUsername().trim();
            String email = (sec.adminEmail() == null || sec.adminEmail().isBlank()) ? "admin@localhost" : sec.adminEmail().trim();
            String configuredPassword = sec.adminPassword();

            boolean generated = configuredPassword == null || configuredPassword.isBlank();
            String initialPassword = generated ? generateRandomPassword(20) : configuredPassword;

            AppUser admin = new AppUser(
                    username,
                    email,
                    passwordEncoder.encode(initialPassword),
                    "ADMIN",
                    generated
            );
            userRepository.save(admin);

            if (generated) {
                LOG.warn("=================================================================");
                LOG.warn("BOOTSTRAP ADMIN CREATED (no APP_ADMIN_PASSWORD configured)");
                LOG.warn("  Email:    {}", email);
                LOG.warn("  Password: {}", initialPassword);
                LOG.warn("  You will be forced to change this password on first login.");
                LOG.warn("=================================================================");
            } else {
                LOG.info("Bootstrap admin user created for email {} from APP_ADMIN_EMAIL/APP_ADMIN_PASSWORD", email);
            }
        }
    }

    private static String generateRandomPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }
}
