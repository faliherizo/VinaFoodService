package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Code d'une stratégie de recommandation offerte par le logiciel (ex. {@code ingredients-communs}), choisie à la lecture (ADR 0143). */
public record CodeRecommandation(String valeur) implements Comparable<CodeRecommandation> {

    static final int LONGUEUR_MAXIMALE = 40;
    public static final String INCONNUE = "menu.recommandation.strategie-inconnue";
    public static final String CHAMP = "strategie";

    public CodeRecommandation {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, INCONNUE);
        }
    }

    @Override
    public int compareTo(CodeRecommandation autre) {
        return valeur.compareTo(autre.valeur);
    }
}
