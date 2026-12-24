package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une photo ne se joint qu'au dernier constat non conforme d'un article (VF-91) : 409. */
public class PhotoSansNonConformite extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.photo-sans-non-conformite";

    public PhotoSansNonConformite() {
        super(CODE);
    }
}
