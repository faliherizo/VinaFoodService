package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Les paramètres de la détection valent pour tout le tenant : une permission de configuration limitée à des sites ne suffit pas (403). */
public class ParametresAnomaliesHorsPortee extends AccesInterdit {

    public static final String CODE = "pilotage.anomalies.hors-portee";

    public ParametresAnomaliesHorsPortee() {
        super(CODE);
    }
}
