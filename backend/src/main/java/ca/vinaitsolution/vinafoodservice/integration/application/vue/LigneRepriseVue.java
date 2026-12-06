package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;
import java.util.Map;

/**
 * Ligne d'un fichier de reprise contrôlée aux frontières : son numéro (en-tête = 1), ses valeurs sans espaces de bord, indexées par
 * le nom fr-CA de leur colonne, et l'erreur de lecture qui la rejette déjà (formule, caractère de contrôle, guillemet non fermé,
 * nombre de colonnes ; ses valeurs sont alors celles qui ont pu être lues, peut-être aucune). Le module cible reçoit chaque ligne,
 * même illisible : il sait seul quelles lignes forment un même objet (les ingrédients d'une recette).
 */
public record LigneRepriseVue(int numero, Map<String, String> valeurs, List<ErreurRepriseVue> erreursLecture) {

    public LigneRepriseVue {
        valeurs = Map.copyOf(valeurs);
        erreursLecture = List.copyOf(erreursLecture);
    }

    /** Ligne lisible. */
    public LigneRepriseVue(int numero, Map<String, String> valeurs) {
        this(numero, valeurs, List.of());
    }

    /** Valeur de la colonne ; vide si la colonne est absente ou la cellule vide. */
    public String valeur(String colonne) {
        return valeurs.getOrDefault(colonne, "");
    }
}
