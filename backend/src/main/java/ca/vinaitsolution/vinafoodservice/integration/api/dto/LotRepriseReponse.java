package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Lot de reprise : numéro, type, option d'activation, état, compteurs de lignes, instants et version (à renvoyer en If-Match). */
public record LotRepriseReponse(UUID id, int numero, String type, boolean activer, String etat, CompteursLotRepriseReponse lignes,
                                Instant deposeLe, Instant appliqueLe, int applications, long version) {

    /** Lignes en tout, à appliquer, déjà présentes, appliquées et rejetées. */
    public record CompteursLotRepriseReponse(int total, int aAppliquer, int inchangees, int appliquees, int rejetees) {
    }
}
