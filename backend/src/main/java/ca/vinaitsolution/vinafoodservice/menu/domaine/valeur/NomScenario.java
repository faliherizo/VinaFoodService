package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom d'un scénario de simulation : 1 à {@value #LONGUEUR_MAXIMALE} caractères, sans blancs aux extrémités. */
public record NomScenario(String valeur) {

    public static final int LONGUEUR_MAXIMALE = 120;
    public static final String INVALIDE = "menu.simulation.nom-invalide";

    public NomScenario {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
