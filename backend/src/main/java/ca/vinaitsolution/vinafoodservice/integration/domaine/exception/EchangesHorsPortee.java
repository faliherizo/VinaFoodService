package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Les connecteurs valent pour tout le tenant : refusés à qui ne détient la permission que sur certains sites (ADR 0107) : 403. */
public class EchangesHorsPortee extends AccesInterdit {

    public static final String CODE = "integration.echanges.portee-refusee";

    public EchangesHorsPortee() {
        super(CODE);
    }
}
