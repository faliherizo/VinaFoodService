package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'une liste de prix telle que reçue : numéro dans le fichier, code produit et prix écrits, et l'erreur de lecture que le
 * contrôle aux frontières y a trouvée (guillemet non fermé, nombre de colonnes, formule).
 */
public record LigneSaisie(int numero, String codeProduit, String prix, Optional<ErreurLigne> erreurLecture) {

    public LigneSaisie {
        Objects.requireNonNull(codeProduit, "codeProduit");
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(erreurLecture, "erreurLecture");
    }
}
