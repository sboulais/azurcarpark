package com.azurcarpark.demo.integration.model;

/**
 * @deprecated Remplacé par {@link PartnerSyncStatus} (P2.053 — alignement roadmap).
 *             Ne plus utiliser dans du nouveau code.
 */
@Deprecated(since = "P2.053", forRemoval = true)
public enum TransmissionStatus {
    NONE, PENDING, SENT, FAILED
}
