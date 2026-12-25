package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le bon n'est pas en échec d'envoi : rien à renvoyer : 409. */
public class EnvoiNonEnEchec extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.envoi-non-en-echec";

    public EnvoiNonEnEchec() {
        super(CODE);
    }
}
