package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun groupe provisionné de cet identifiant dans le tenant. */
public class GroupeProvisionneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.scim.groupe-introuvable";

    public GroupeProvisionneIntrouvable() {
        super(CODE);
    }
}
