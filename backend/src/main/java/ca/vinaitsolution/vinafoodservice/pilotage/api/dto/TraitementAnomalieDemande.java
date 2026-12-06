package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.UUID;

/**
 * Traitement d'une anomalie : clé et site de l'anomalie, décision (PRISE_EN_CHARGE, JUSTIFIEE ou EXCLUE), motif (exigé pour JUSTIFIEE
 * et EXCLUE, 500 caractères au plus).
 */
public record TraitementAnomalieDemande(String cle, UUID siteId, String decision, String motif) {
}
