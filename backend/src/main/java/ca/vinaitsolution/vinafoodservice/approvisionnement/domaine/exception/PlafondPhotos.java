package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Au plus trois photos par article et par réception (VF-91) : 409. */
public class PlafondPhotos extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.plafond-photos";

    public PlafondPhotos() {
        super(CODE);
    }
}
