package com.azurcarpark.demo.securite.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuration Spring des beans liés aux utilisateurs de démonstration.
 *
 * <p>Responsabilités :
 * <ul>
 *   <li>Fourniture du {@link PasswordEncoder} BCrypt utilisé pour encoder et vérifier
 *       les mots de passe en mémoire.</li>
 * </ul>
 *
 * <p>Les utilisateurs eux-mêmes sont définis dans {@link DemoUserDetailsService}.
 */
@Configuration
public class SecurityUsersConfig {

    /**
     * Encodeur de mots de passe BCrypt.
     *
     * <p>Utilisé à la fois pour l'encodage lors de l'initialisation des utilisateurs
     * et pour la vérification lors de l'authentification par Spring Security.
     *
     * @return un {@link BCryptPasswordEncoder} avec la force par défaut (10 itérations)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

