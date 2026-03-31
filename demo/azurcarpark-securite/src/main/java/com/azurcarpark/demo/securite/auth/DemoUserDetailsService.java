package com.azurcarpark.demo.securite.auth;

import com.azurcarpark.demo.securite.model.SecurityRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service d'authentification en mémoire pour les utilisateurs de démonstration.
 *
 * <p>Trois utilisateurs sont préconfigurés :
 * <table border="1">
 *   <tr><th>Identifiant</th><th>Mot de passe</th><th>Rôle</th></tr>
 *   <tr><td>{@code admin}</td><td>{@code admin123}</td><td>{@link SecurityRole#ADMIN}</td></tr>
 *   <tr><td>{@code manager}</td><td>{@code manager123}</td><td>{@link SecurityRole#MANAGER}</td></tr>
 *   <tr><td>{@code readonly}</td><td>{@code readonly123}</td><td>{@link SecurityRole#READONLY}</td></tr>
 * </table>
 *
 * <p><strong>Note :</strong> cette implémentation est destinée à la démonstration uniquement.
 * Elle devra être remplacée par une persistance en base ou un IAM externe en production.
 */
@Service
public class DemoUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(DemoUserDetailsService.class);

    private final Map<String, UserDetails> users;

    /**
     * Initialise les utilisateurs en mémoire avec des mots de passe encodés en BCrypt.
     *
     * @param passwordEncoder l'encodeur de mots de passe fourni par {@link SecurityUsersConfig}
     */
    public DemoUserDetailsService(final PasswordEncoder passwordEncoder) {
        this.users = Map.of(
                "admin", buildUser("admin", "admin123", SecurityRole.ADMIN, passwordEncoder),
                "manager", buildUser("manager", "manager123", SecurityRole.MANAGER, passwordEncoder),
                "readonly", buildUser("readonly", "readonly123", SecurityRole.READONLY, passwordEncoder)
        );
        log.info("SECURITY_EVENT=SECURITY_CONFIGURATION outcome=SUCCESS correlationId=n/a message=\"Utilisateurs de démonstration initialisés\"");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Retourne une <em>copie défensive</em> de l'objet {@link UserDetails} mis en cache.
     * Sans cette copie, {@code DaoAuthenticationProvider} appelle {@code eraseCredentials()}
     * après chaque authentification réussie, ce qui annule le mot de passe directement
     * sur l'objet stocké dans la {@code Map} — rendant toute authentification ultérieure
     * impossible sans redémarrage de l'application.
     *
     * @throws UsernameNotFoundException si l'identifiant est inconnu
     */
    @Override
    public UserDetails loadUserByUsername(final String username) {
        final UserDetails userDetails = users.get(username);
        if (userDetails == null) {
            log.warn("SECURITY_EVENT=AUTHENTICATION_FAILURE outcome=FAILED user={} code=UNAUTHORIZED correlationId=n/a message=\"Identifiant inconnu\"",
                    username);
            throw new UsernameNotFoundException("Identifiant inconnu : " + username);
        }
        // Copie défensive : eraseCredentials() du DaoAuthenticationProvider ne modifie
        // pas l'objet en cache (dont le mot de passe doit rester disponible pour les
        // requêtes suivantes).
        return User.withUserDetails(userDetails).build();
    }

    // -------------------------------------------------------------------------
    // Utilitaires privés
    // -------------------------------------------------------------------------

    private static UserDetails buildUser(
            final String username,
            final String rawPassword,
            final SecurityRole role,
            final PasswordEncoder encoder) {
        return User.builder()
                .username(username)
                .password(encoder.encode(rawPassword))
                .roles(role.roleName())
                .build();
    }
}

