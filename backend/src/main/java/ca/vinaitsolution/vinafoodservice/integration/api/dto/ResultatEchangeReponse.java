package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Résultat d'un tirage ou d'un essai : type, résultat, code d'erreur (à traduire) et, pour un tirage, la liste de prix chargée et ses
 * compteurs (lignes, quarantaine, erreurs) comme pour un fichier (VF-03).
 */
public record ResultatEchangeReponse(String type, String resultat, String code, ListePrixTireeReponse liste, List<String> absentes) {

    /** Liste de prix chargée par le tirage, son état et ses compteurs. */
    public record ListePrixTireeReponse(UUID liste, String etat, int lignes, int enQuarantaine, int enErreur) {
    }
}
