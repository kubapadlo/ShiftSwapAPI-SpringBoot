// ManagerInitializer przy starcie aplikacji tworzy konto MANAGER z MANAGER_EMAIL i MANAGER_PASSWORD, jeśli takiego użytkownika jeszcze nie ma w bazie.
// Jest konieczny, bo rejestracja zawsze tworzy tylko konta EMPLOYEE

package com.shiftswap.config;

import com.shiftswap.entity.Role;
import com.shiftswap.entity.User;
import com.shiftswap.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class ManagerInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String managerEmail;
    private final String managerPassword;

    public ManagerInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
                              @Value("${app.manager.email}") String managerEmail,
                              @Value("${app.manager.password}") String managerPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.managerEmail = managerEmail;
        this.managerPassword = managerPassword;
    }

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmail(managerEmail)) {
            return;
        }
        User manager = new User();
        manager.setEmail(managerEmail);
        manager.setPasswordHash(passwordEncoder.encode(managerPassword));
        manager.setName("Manager");
        manager.setRole(Role.MANAGER);
        userRepository.save(manager);
    }
}
