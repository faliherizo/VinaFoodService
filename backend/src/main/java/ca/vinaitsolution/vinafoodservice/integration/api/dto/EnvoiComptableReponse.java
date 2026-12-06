package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Envoi de la boîte d'envoi comptable (VF-27, I7, I9) : nature ({@code ENGAGEMENT}, {@code DEMANDE_CREDIT}, {@code DEMANDE_CHARGE}),
 * fait d'origine, référence et suivi.
 */
public record EnvoiComptableReponse(UUID id, String type, UUID fait, String reference, SuiviEnvoiComptableReponse suivi) {

    /** État, essais, prochain essai, dernier code d'erreur (à traduire) et instants. */
    public record SuiviEnvoiComptableReponse(String etat, int essais, Instant prochainEssai, String dernierCode, Instant programmeLe,
                                             Instant envoyeLe) {
    }
}
