package com.azurcarpark.demo.securite.config;

import com.azurcarpark.demo.securite.handler.RestAccessDeniedHandler;
import com.azurcarpark.demo.securite.handler.RestAuthenticationEntryPoint;
import com.azurcarpark.demo.securite.model.SecurityRole;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration centrale de Spring Security pour AzurCarPark.
 *
 * <p>Authentification HTTP Basic stateless. CSRF desactive. Endpoints /api/** proteges.
 * Reponses 401/403 conformes au contrat P1.003.
 *
 * <pre>
 * GET    /api/**  -> READONLY, MANAGER, ADMIN
 * POST   /api/**  -> MANAGER, ADMIN
 * PUT    /api/**  -> MANAGER, ADMIN
 * DELETE /api/**  -> ADMIN
 * </pre>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private final RestAccessDeniedHandler restAccessDeniedHandler;
    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;

    public SecurityConfig(
            final RestAuthenticationEntryPoint restAuthenticationEntryPoint,
            final RestAccessDeniedHandler restAccessDeniedHandler,
            final UserDetailsService userDetailsService,
            final PasswordEncoder passwordEncoder) {
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
        this.restAccessDeniedHandler = restAccessDeniedHandler;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    public SecurityFilterChain filterChain(final HttpSecurity http) throws Exception {
        http
                .authenticationProvider(daoAuthenticationProvider())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**")
                                .hasAnyRole(
                                        SecurityRole.READONLY.roleName(),
                                        SecurityRole.MANAGER.roleName(),
                                        SecurityRole.ADMIN.roleName())
                        .requestMatchers(HttpMethod.POST, "/api/**")
                                .hasAnyRole(SecurityRole.MANAGER.roleName(), SecurityRole.ADMIN.roleName())
                        .requestMatchers(HttpMethod.PUT, "/api/**")
                                .hasAnyRole(SecurityRole.MANAGER.roleName(), SecurityRole.ADMIN.roleName())
                        .requestMatchers(HttpMethod.DELETE, "/api/**")
                                .hasRole(SecurityRole.ADMIN.roleName())
                        .anyRequest().authenticated()
                )
                .httpBasic(basic ->
                        basic.authenticationEntryPoint(restAuthenticationEntryPoint))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint)
                        .accessDeniedHandler(restAccessDeniedHandler));
        return http.build();
    }

    private DaoAuthenticationProvider daoAuthenticationProvider() {
        final DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }
}
