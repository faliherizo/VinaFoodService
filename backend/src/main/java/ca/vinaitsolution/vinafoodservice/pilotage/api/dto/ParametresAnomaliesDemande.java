package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;

/** Paramètres des anomalies saisis : réglage de chaque type. */
public record ParametresAnomaliesDemande(List<ReglageAnomalieDemande> reglages) {

    /** Type, activation, seuil et fenêtre (0 pour un type sans fenêtre). */
    public record ReglageAnomalieDemande(String type, Boolean actif, Integer seuil, Integer fenetre) {
    }
}
