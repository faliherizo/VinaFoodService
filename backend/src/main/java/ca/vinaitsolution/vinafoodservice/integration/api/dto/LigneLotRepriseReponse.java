package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.List;

/** Ligne du rapport d'un lot : numéro dans le fichier (en-tête = 1), statut, clé naturelle et erreurs par colonne. */
public record LigneLotRepriseReponse(int numero, String statut, String cle, List<ErreurLigneLotRepriseReponse> erreurs) {

    /** Erreur : colonne fautive (nom fr-CA du gabarit ; absente pour la ligne entière) et code stable à traduire. */
    public record ErreurLigneLotRepriseReponse(String colonne, String code) {
    }
}
