package com.parkinggarage.config;

import com.parkinggarage.domain.AppUser;
import com.parkinggarage.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first attendant account so a fresh database is usable. The password is hashed
 * here rather than stored in a migration, which keeps credentials out of the repository and
 * lets a deployment set its own through the environment.
 *
 * <p>The configured password is authoritative: if the account already exists with a
 * different password, the stored hash is replaced. Changing the deployment's secret and
 * restarting the application is therefore enough to change the password.
 */
@Component
public class DefaultUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultUserInitializer.class);

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public DefaultUserInitializer(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.default-user.username}") String username,
            @Value("${app.default-user.password}") String password) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        appUserRepository.findByUsername(username).ifPresentOrElse(
                user -> {
                    if (passwordEncoder.matches(password, user.getPasswordHash())) {
                        return;
                    }
                    user.changePasswordHash(passwordEncoder.encode(password));
                    appUserRepository.save(user);
                    log.info("Updated the password of the default attendant account '{}'", username);
                },
                () -> {
                    appUserRepository.save(new AppUser(username, passwordEncoder.encode(password)));
                    log.info("Created the default attendant account '{}'", username);
                });
    }
}
