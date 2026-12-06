package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Les paramètres des alertes valent pour tout le tenant : une permission de configuration limitée à des sites ne suffit pas (403). */
public class ParametresAlertesHorsPortee extends AccesInterdit {

    public static final String CODE = "pilotage.alertes.hors-portee";

    public ParametresAlertesHorsPortee() {
        super(CODE);
    }
}
