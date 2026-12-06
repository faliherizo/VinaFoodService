package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Seule une commande validée et envoyée au fournisseur se réceptionne : 409. */
public class CommandeNonEnvoyee extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.commande-non-envoyee";

    public CommandeNonEnvoyee() {
        super(CODE);
    }
}
