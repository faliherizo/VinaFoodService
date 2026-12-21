package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/**
 * Type de données repris : code, colonnes de son gabarit dans l'ordre du fichier, clé naturelle d'une ligne et date d'ouverture admise
 * ou non au dépôt.
 */
public record TypeRepriseReponse(String type, List<ColonneGabaritRepriseReponse> colonnes, String cleNaturelle,
                                 boolean accepteDateOuverture) {

    /** Colonne du gabarit : nom dans l'en-tête fr-CA et en-CA, et si elle est obligatoire. */
    public record ColonneGabaritRepriseReponse(String nomFr, String nomEn, boolean obligatoire) {
    }
}
