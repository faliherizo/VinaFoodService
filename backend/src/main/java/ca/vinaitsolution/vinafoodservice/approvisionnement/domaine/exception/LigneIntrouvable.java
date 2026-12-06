package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** La commande n'a aucune ligne pour cette denrée : 404. */
public class LigneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.commande.ligne-introuvable";

    public LigneIntrouvable() {
        super(CODE);
    }
}
