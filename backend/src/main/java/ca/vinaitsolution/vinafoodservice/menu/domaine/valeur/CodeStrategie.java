package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Code d'une stratégie de composition offerte par le logiciel (ex. {@code non-redondance}), choisie par une règle du tenant. */
public record CodeStrategie(String valeur) implements Comparable<CodeStrategie> {

    static final int LONGUEUR_MAXIMALE = 40;
    public static final String INCONNUE = "menu.regle.strategie-inconnue";

    public CodeStrategie {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("strategie", INCONNUE);
        }
    }

    @Override
    public int compareTo(CodeStrategie autre) {
        return valeur.compareTo(autre.valeur);
    }
}
