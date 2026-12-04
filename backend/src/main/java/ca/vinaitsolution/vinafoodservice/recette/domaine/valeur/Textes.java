package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Règle partagée des textes libres du bottin : longueur bornée, aucun caractère de contrôle (PostgreSQL refuse {@code NUL}, et un
 * saut de ligne caché fausserait l'affichage) ; rendu sans espaces de bord.
 */
final class Textes {

    private Textes() {
    }

    static String lire(String valeur, Bornes bornes, String champ, String code) {
        if (valeur == null || valeur.chars().anyMatch(Character::isISOControl)) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        String nettoye = valeur.strip();
        if (nettoye.length() < bornes.minimum() || valeur.length() > bornes.maximum()) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        return nettoye;
    }

    /** Longueurs admises, bords exclus du minimum et inclus dans le maximum. */
    record Bornes(int minimum, int maximum) {
    }
}
