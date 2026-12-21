package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Lot de reprise : numéro, type, option d'activation, date d'ouverture (nulle si non saisie), état, compteurs de lignes, instants et
 * version (à renvoyer en If-Match).
 */
public record LotRepriseReponse(UUID id, int numero, String type, boolean activer, LocalDate dateOuverture, String etat,
                                CompteursLotRepriseReponse lignes, Instant deposeLe, Instant appliqueLe, int applications, long version) {

    /** Lignes en tout, à appliquer, déjà présentes, appliquées et rejetées. */
    public record CompteursLotRepriseReponse(int total, int aAppliquer, int inchangees, int appliquees, int rejetees) {
    }
}
