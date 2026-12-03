package ca.vinaitsolution.vinafoodservice.retention.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Demande de disposition déjà approuvée et exécutée (409). */
public class DispositionDejaApprouvee extends ConflitMetier {

    public DispositionDejaApprouvee() {
        super("retention.disposition.deja-approuvee");
    }
}
