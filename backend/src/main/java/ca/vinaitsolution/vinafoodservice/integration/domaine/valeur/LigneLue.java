package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne de données d'un fichier tabulaire : son numéro dans le fichier (l'en-tête est la ligne 1), ses valeurs dans l'ordre des
 * colonnes attendues et, si elle est fautive, son erreur (ses valeurs sont alors celles qui ont pu être lues, peut-être aucune).
 */
public record LigneLue(int numero, List<String> valeurs, Optional<ErreurLecture> erreur) {

    public LigneLue {
        valeurs = List.copyOf(valeurs);
        Objects.requireNonNull(erreur, "erreur");
    }
}
