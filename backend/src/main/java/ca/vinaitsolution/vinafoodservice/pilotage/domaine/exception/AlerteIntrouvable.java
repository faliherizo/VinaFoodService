package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Alerte inexistante aujourd'hui, ou hors de ce que l'utilisateur lit (type, site, tenant) : 404, sans distinction (ADR 0101). */
public class AlerteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pilotage.alerte.introuvable";

    public AlerteIntrouvable() {
        super(CODE);
    }
}
