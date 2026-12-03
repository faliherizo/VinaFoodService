package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Code inconnu, tenant suspendu ou sans fournisseur : même réponse, pour ne rien révéler (MT-12, règle 7). */
public class OrganisationIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.organisation-introuvable";

    public OrganisationIntrouvable() {
        super(CODE);
    }
}
