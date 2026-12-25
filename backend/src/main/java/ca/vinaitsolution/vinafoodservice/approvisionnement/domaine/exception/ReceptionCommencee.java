package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une réception de la commande est commencée : elle ne s'annule ni ne s'amende plus (le reliquat se solde, VF-91) : 409. */
public class ReceptionCommencee extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.reception-commencee";

    public ReceptionCommencee() {
        super(CODE);
    }
}
