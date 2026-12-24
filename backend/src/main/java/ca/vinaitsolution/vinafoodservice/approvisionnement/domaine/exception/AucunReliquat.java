package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Aucun reliquat n'est attendu : la réception est en cours, ou la commande est déjà soldée (VF-91) : 409. */
public class AucunReliquat extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.aucun-reliquat";

    public AucunReliquat() {
        super(CODE);
    }
}
