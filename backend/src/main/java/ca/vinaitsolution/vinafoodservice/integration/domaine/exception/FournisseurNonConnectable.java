package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Le fournisseur n'est pas une organisation partenaire de nature fournisseur du tenant : 404. */
public class FournisseurNonConnectable extends RessourceIntrouvable {

    public static final String CODE = "integration.echanges.fournisseur-introuvable";

    public FournisseurNonConnectable() {
        super(CODE);
    }
}
