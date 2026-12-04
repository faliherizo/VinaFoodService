package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune organisation partenaire du tenant ne porte cet identifiant. */
public class OrganisationPartenaireIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.organisation.introuvable";

    public OrganisationPartenaireIntrouvable() {
        super(CODE);
    }
}
