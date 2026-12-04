package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun compte provisionné par SCIM de cet identifiant dans le tenant (un compte inscrit à la main n'est pas servi par SCIM). */
public class CompteProvisionneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.scim.utilisateur-introuvable";

    public CompteProvisionneIntrouvable() {
        super(CODE);
    }
}
