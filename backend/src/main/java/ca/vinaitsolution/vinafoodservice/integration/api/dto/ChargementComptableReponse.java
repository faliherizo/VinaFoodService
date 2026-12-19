package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Chargement de données comptables (VF-27, I7, I8) : données ({@code BUDGETS}, {@code FACTURES}, {@code PAIEMENTS}), déclenchement
 * ({@code PLANIFIE}, {@code MANUEL}), début et fin, relecture complète de l'échange (VF-41), code de l'échec éventuel et compteurs.
 */
public record ChargementComptableReponse(UUID id, String type, String declenchement, Instant debut, Instant fin, boolean complet, String echec,
                                         CompteursChargementComptableReponse compteurs) {

    /** Lignes lues, importées, déjà présentes et mises en quarantaine. */
    public record CompteursChargementComptableReponse(int lues, int importees, int dejaPresentes, int rejetees) {
    }
}
