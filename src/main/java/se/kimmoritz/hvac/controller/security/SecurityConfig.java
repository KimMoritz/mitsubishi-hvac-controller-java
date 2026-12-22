package se.kimmoritz.hvac.controller.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import se.kimmoritz.hvac.controller.config.HvacProperties;
import se.kimmoritz.hvac.controller.repository.AppUserRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Strong adaptive BCrypt cost factor (12)
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            HvacProperties properties,
            AppUserRepository userRepository
    ) throws Exception {
        LoginRateLimitFilter rateLimitFilter = new LoginRateLimitFilter(properties.security().ipRateLimitPerMinute());
        PasswordChangeEnforcementFilter passwordChangeFilter = new PasswordChangeEnforcementFilter(userRepository);

        http
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(passwordChangeFilter, UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/home", "/login", "/css/**", "/actuator/health").permitAll()
                .requestMatchers("/register").hasRole("ADMIN")
                .requestMatchers("/settings", "/power", "/reset-password").authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .defaultSuccessUrl("/settings", false)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("HVAC_SESSION")
                .permitAll()
            )
            .sessionManagement(session -> session
                .sessionFixation(fix -> fix.changeSessionId())
                .maximumSessions(2)
            )
            .headers(headers -> {
                headers
                    .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'self'; " +
                            "style-src 'self'; " +
                            "script-src 'none'; " +
                            "img-src 'self'; " +
                            "font-src 'self'; " +
                            "form-action 'self'; " +
                            "frame-ancestors 'none'; " +
                            "base-uri 'self'"
                    ))
                    .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny)
                    .contentTypeOptions(contentType -> {})
                    .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                    .permissionsPolicyHeader(perm -> perm.policy("geolocation=(), microphone=(), camera=()"));

                if (properties.security().hstsEnabled()) {
                    headers.httpStrictTransportSecurity(hsts -> hsts
                            .includeSubDomains(true)
                            .maxAgeInSeconds(31_536_000));
                } else {
                    headers.httpStrictTransportSecurity(HeadersConfigurer.HstsConfig::disable);
                }
            });

        return http.build();
    }
}
