package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Anomalie inexistante sur la période examinable, ou hors de ce que l'utilisateur lit (type, site, tenant) : 404 (ADR 0101). */
public class AnomalieIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pilotage.anomalie.introuvable";

    public AnomalieIntrouvable() {
        super(CODE);
    }
}
