package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;

import java.time.Duration;

/**
 * La personne, ou l'instance, tient déjà le nombre maximal de flux du compteur (VF-77, ADR 0194) : 429, nouvel essai dans une minute ;
 * le compteur reste relu chaque minute.
 */
public class FluxAvisSature extends DebitDepasse {

    public static final String CODE = "pilotage.avis.flux-sature";
    public static final Duration REESSAYER_DANS = Duration.ofMinutes(1);

    public FluxAvisSature() {
        super(CODE, REESSAYER_DANS);
    }
}
