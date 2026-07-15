package com.febin.ecomm.auth.service;

import com.febin.ecomm.auth.model.AdminModel;
import com.febin.ecomm.auth.model.SellerModel;
import com.febin.ecomm.auth.model.UserModel;
import com.febin.ecomm.auth.repository.AdminAuthRepository;
import com.febin.ecomm.auth.repository.SellerAuthRepository;
import com.febin.ecomm.auth.repository.UserAuthRepository;
import com.febin.ecomm.security.CustomUserDetails;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Bridges your application's JPA entities (User / Seller / Admin) with Spring Security.
 *
 * <p>Instead of using JdbcUserDetailsManager (which owns its own {@code users} table and collides
 * with the entity tables), this service loads the principal directly from the same
 * persistence store your app already uses. The Basic Auth username is the account's email,
 * which is looked up across all three tables. The matching table determines the role.</p>
 *
 * <p>Returns a {@link CustomUserDetails} so the authenticated principal carries
 * application-specific fields (id, name, email) accessible without extra DB queries.</p>
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAuthRepository userAuthRepository;
    private final SellerAuthRepository sellerAuthRepository;
    private final AdminAuthRepository adminAuthRepository;

    public CustomUserDetailsService(
            UserAuthRepository userAuthRepository,
            SellerAuthRepository sellerAuthRepository,
            AdminAuthRepository adminAuthRepository) {
        this.userAuthRepository = userAuthRepository;
        this.sellerAuthRepository = sellerAuthRepository;
        this.adminAuthRepository = adminAuthRepository;
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String email) throws UsernameNotFoundException {
        // 1. Regular user
        UserModel user = userAuthRepository.findByEmail(email);
        if (user != null) {
            return buildUserDetails(user.getId(), user.getName(), user.getEmail(),
                    user.getPassword(), user.getRoles());
        }

        // 2. Seller
        SellerModel seller = sellerAuthRepository.findByEmail(email);
        if (seller != null) {
            return buildUserDetails(seller.getId(), seller.getName(), seller.getEmail(),
                    seller.getPassword(), seller.getRoles());
        }

        // 3. Admin
        AdminModel admin = adminAuthRepository.findByEmail(email);
        if (admin != null) {
            return buildUserDetails(admin.getId(), admin.getName(), admin.getEmail(),
                    admin.getPassword(), admin.getRoles());
        }

        throw new UsernameNotFoundException("No account found with email: " + email);
    }

    private CustomUserDetails buildUserDetails(Long id, String name, String email,
                                                String encodedPassword, String roles) {
        // Each entity's `roles` field holds a single Spring Security authority, e.g. "ROLE_ADMIN".
        GrantedAuthority authority = new SimpleGrantedAuthority(roles);
        return new CustomUserDetails(id, name, email, encodedPassword, List.of(authority));
    }
}
