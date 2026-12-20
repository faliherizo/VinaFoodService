package ca.vinaitsolution.vinafoodservice.configuration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun profil de tableau de bord de cet identifiant dans le tenant (VF-52). */
public class ProfilCompositionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "configuration.tableau.profil-introuvable";

    public ProfilCompositionIntrouvable() {
        super(CODE);
    }
}
