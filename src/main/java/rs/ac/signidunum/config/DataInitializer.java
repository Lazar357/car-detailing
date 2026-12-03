package rs.ac.signidunum.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import rs.ac.signidunum.entity.Role;
import rs.ac.signidunum.entity.User;
import rs.ac.signidunum.repo.UserRepository;
import rs.ac.signidunum.util.TextUtils;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final int MIN_ADMIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.name:Administrator}")
    private String adminName;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.phone:0661111111}")
    private String adminPhone;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        if (adminPassword.length() < MIN_ADMIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD is shorter than {} characters; admin account was not created.",
                    MIN_ADMIN_PASSWORD_LENGTH);
            return;
        }
        String normalizedEmail = TextUtils.normalizeEmail(adminEmail);
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isEmpty()) {
            User admin = new User();
            admin.setName(adminName);
            admin.setEmail(normalizedEmail);
            admin.setPhone(TextUtils.normalizePhone(adminPhone));
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
            log.info("Initial admin account created for {}", normalizedEmail);
        }
    }
}
