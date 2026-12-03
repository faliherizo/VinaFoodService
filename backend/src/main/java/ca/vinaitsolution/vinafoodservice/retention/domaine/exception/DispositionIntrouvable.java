package ca.vinaitsolution.vinafoodservice.retention.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Demande de disposition absente du tenant (404, comme celle d'un autre tenant). */
public class DispositionIntrouvable extends RessourceIntrouvable {

    public DispositionIntrouvable() {
        super("retention.disposition.introuvable");
    }
}
