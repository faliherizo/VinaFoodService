package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un groupe provisionné de ce nom existe déjà dans le tenant. */
public class NomGroupeDejaUtilise extends ConflitMetier {

    public static final String CODE = "identite.scim.groupe-deja-existant";

    public NomGroupeDejaUtilise() {
        super(CODE);
    }
}
