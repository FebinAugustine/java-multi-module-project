package com.febin.ecomm.security;

import com.febin.ecomm.security.jjwt.AuthEntryPointJwt;
import com.febin.ecomm.security.jjwt.AuthTokenFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.List;


@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(
        prePostEnabled = true, // Enables modern @PreAuthorize and @PostAuthorize
        securedEnabled = true
)
public class SecurityConfig {

    // 1. Instance of our Custom Unauthorised Response
    private final AuthEntryPointJwt unauthorizedHandler;
    private final UserDetailsService userDetailsService;

    private final Environment environment;

    // Fixed: Clean Constructor Injection replacing field @Autowired for better testability
    public SecurityConfig(AuthEntryPointJwt unauthorizedHandler, UserDetailsService userDetailsService, Environment environment) {
        this.unauthorizedHandler = unauthorizedHandler;
        this.userDetailsService = userDetailsService;
        this.environment = environment;
    }

    // Our custom Auth Token Filter
    @Bean
    public AuthTokenFilter authTokenFilterBean() {
        return new AuthTokenFilter();
    }

    // We are Creating  a Bean of Auth Manager so to use it globally
    @Bean
    public AuthenticationManager authenticationManagerBean(AuthenticationConfiguration builder) throws Exception {
        return builder.getAuthenticationManager();
    }

    /**
     * BCrypt password encoder. Used both by Spring Security's authentication
     * (Basic Auth) and by the signup/login services when hashing/verifying passwords.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {

        // 1. Production-Grade CORS integration
        http.cors(cors -> cors.configurationSource(corsConfigurationSource()));


        // Check if the current active environment is set to 'dev'
        boolean isDevelopment = Arrays.asList(environment.getActiveProfiles()).contains("dev");
//        log.info("Development mode: " + isDevelopment);

        if (isDevelopment) {
            // Disable csrf For DEV
            http.csrf(AbstractHttpConfigurer::disable);
        } else {
            // 2. Cookie-Safe CSRF Configuration FOR PRODUCTION
            // Generates an HttpOnly cookie containing a token that the frontend reads and echoes back in custom headers
            CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
            requestHandler.setCsrfRequestAttributeName("_csrf");

            http.csrf(csrf -> csrf
                    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()) // Frontend needs to read this token once
                    .csrfTokenRequestHandler(requestHandler)
                    .ignoringRequestMatchers("/api/public/**", "/h2-console/**") // Allow initial login/register to pass without CSRF tokens
            );
        }




        // 3. Stateless Engine: session management (no JSESSIONID cookies).
        http.sessionManagement(session
                -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // 4. Exception Handler: This will handle the unauthorised requests
        http.exceptionHandling(exception -> {
            exception.authenticationEntryPoint(unauthorizedHandler);
        });

        // 5. Filter Pipeline Registration: Added our custom auth filter
        // before in-build username password auth.
        http.addFilterBefore(authTokenFilterBean(), UsernamePasswordAuthenticationFilter.class);

        // 6. Access Matrix Strategy: Endpoints that bypass authentication (H2 console for dev only).
        http.authorizeHttpRequests((requests)
                -> requests.requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/auth/**").authenticated()
                .anyRequest().authenticated());

        // Basic Auth (default entry point returns 401 on bad credentials).
        // Commented out basic auth as we are moving on to JWT toke based auth.
        // http.httpBasic(withDefaults());

        // 7. Secure Clickjacking Protection: Allow H2 console frames;
        http.headers(headers ->
                headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));

        return http.build();
    }

    /**
     * Lockdown CORS configurations to prevent unauthorized script injections.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Replace with your exact frontend origins in production (e.g., https://yourstore.com)
        configuration.setAllowedOrigins(List.of("http://localhost:3000", "http://localhost:5173", "http://localhost:8080"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-XSRF-TOKEN", "Cache-Control"));
        configuration.setAllowCredentials(true); // Mandatory true since we are dealing with JWT cookies
        configuration.setMaxAge(3600L); // Cache preflight checks for 1 hour

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
