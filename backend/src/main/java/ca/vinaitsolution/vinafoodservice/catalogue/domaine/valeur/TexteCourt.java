package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Règle partagée des textes libres du catalogue : non vide, borné, sans caractère de contrôle ; rendu sans espaces de bord. */
final class TexteCourt {

    private TexteCourt() {
    }

    static String lire(String valeur, int longueurMaximale, String champ, String code) {
        if (valeur == null || valeur.isBlank() || valeur.length() > longueurMaximale || valeur.chars().anyMatch(Character::isISOControl)) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        return valeur.strip();
    }
}
