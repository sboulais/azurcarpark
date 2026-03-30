package com.azurcarpark.demo.common.audit.support;

/**
 * Porte l'identifiant de corrélation dans le contexte du thread courant.
 *
 * <p>Alimenté par {@link com.azurcarpark.demo.common.audit.web.CorrelationIdFilter}
 * à l'entrée de chaque requête HTTP. Consultable par tout composant applicatif
 * (services métier, audit fonctionnel) sans dépendance au contexte web.
 *
 * <p>Le holder est toujours nettoyé en fin de requête par le filtre.
 */
public final class CorrelationIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private CorrelationIdHolder() {
    }

    /**
     * Retourne l'identifiant de corrélation du thread courant, ou {@code null} si absent.
     */
    public static String get() {
        return HOLDER.get();
    }

    /**
     * Positionne l'identifiant de corrélation pour le thread courant.
     */
    public static void set(final String correlationId) {
        HOLDER.set(correlationId);
    }

    /**
     * Supprime l'identifiant de corrélation du thread courant.
     * À appeler impérativement en fin de traitement pour éviter les fuites.
     */
    public static void clear() {
        HOLDER.remove();
    }
}

