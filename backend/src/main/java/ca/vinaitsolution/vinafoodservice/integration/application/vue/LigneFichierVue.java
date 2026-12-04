package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Optional;

/**
 * Ligne de données d'un fichier tabulaire, publiée aux autres modules : numéro dans le fichier (en-tête = 1), valeurs dans l'ordre
 * des colonnes demandées et, si la ligne est fautive, le code de l'erreur et la colonne en cause (absente : la ligne entière).
 */
public record LigneFichierVue(int numero, List<String> valeurs, Optional<String> codeErreur, Optional<String> colonneFautive) {

    public LigneFichierVue {
        valeurs = List.copyOf(valeurs);
    }
}
