package com.azurcarpark.demo.securite.model;

/**
 * Rôles applicatifs reconnus par Spring Security dans AzurCarPark.
 *
 * <p>Hiérarchie fonctionnelle (du moins au plus privilégié) :
 * <ol>
 *   <li>{@link #READONLY} — lecture seule des ressources</li>
 *   <li>{@link #MANAGER} — lecture + écriture</li>
 *   <li>{@link #ADMIN} — toutes les opérations, y compris la suppression</li>
 * </ol>
 *
 * <p>Utilisation avec Spring Security :
 * <pre>{@code
 * .hasAnyRole(SecurityRole.READONLY.roleName(), SecurityRole.MANAGER.roleName())
 * }</pre>
 */
public enum SecurityRole {

    READONLY,
    MANAGER,
    ADMIN;

    /**
     * Retourne le nom du rôle sans le préfixe {@code ROLE_}, pour utilisation avec
     * {@link org.springframework.security.config.annotation.web.builders.HttpSecurity}.
     *
     * @return le nom du rôle (ex. {@code "ADMIN"})
     */
    public String roleName() {
        return name();
    }

    /**
     * Retourne l'autorité Spring Security au format {@code ROLE_<NOM>}.
     *
     * @return l'autorité (ex. {@code "ROLE_ADMIN"})
     */
    public String authority() {
        return "ROLE_" + name();
    }
}

