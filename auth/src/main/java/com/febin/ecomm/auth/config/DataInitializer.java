package com.febin.ecomm.auth.config;

import com.febin.ecomm.auth.model.AdminModel;
import com.febin.ecomm.auth.model.SellerModel;
import com.febin.ecomm.auth.model.UserModel;
import com.febin.ecomm.auth.repository.AdminAuthRepository;
import com.febin.ecomm.auth.repository.SellerAuthRepository;
import com.febin.ecomm.auth.repository.UserAuthRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds initial accounts so Basic Auth / @PreAuthorize can be exercised out of the box.
 *
 * - admin@gmail.com / admin  -> ROLE_ADMIN  (satisfies @PreAuthorize("hasRole('ADMIN')"))
 * - user@gmail.com  / user   -> ROLE_USER
 *
 * Passwords are BCrypt-encoded. Idempotent: only inserts when the email is absent,
 * so it is safe across restarts (important for the in-memory H2 database).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserAuthRepository userAuthRepository;

    private final SellerAuthRepository sellerAuthRepository;

    private final AdminAuthRepository adminAuthRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserAuthRepository userAuthRepository,
            SellerAuthRepository sellerAuthRepository,
            AdminAuthRepository adminAuthRepository,
            PasswordEncoder passwordEncoder) {
        this.userAuthRepository = userAuthRepository;
        this.sellerAuthRepository = sellerAuthRepository;
        this.adminAuthRepository = adminAuthRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String @NonNull ... args) {
        seedAdmin("admin@gmail.com", "Admin", "admin", "ROLE_ADMIN");
        seedUser("user1@gmail.com", "Test User1", "user1", "ROLE_USER");
        seedSeller("seller1@gmail.com", "Seller1", "seller1", "ROLE_SELLER");
    }

    private void seedUser(String email, String name, String rawPassword, String roles) {
        if (userAuthRepository.findByEmail(email) == null) {
            UserModel user = new UserModel(null, name, email, passwordEncoder.encode(rawPassword), roles);
            userAuthRepository.save(user);
        }
    }

    private void seedSeller(String email, String name, String rawPassword, String roles) {
        if (sellerAuthRepository.findByEmail(email) == null) {
            SellerModel seller = new SellerModel(null, name, email, passwordEncoder.encode(rawPassword), roles);
            sellerAuthRepository.save(seller);
        }
    }

    private void seedAdmin(String email, String name, String rawPassword, String roles) {
        if (adminAuthRepository.findByEmail(email) == null) {
            AdminModel admin = new AdminModel(null, name, email, passwordEncoder.encode(rawPassword), roles);
            adminAuthRepository.save(admin);
        }
    }
}
