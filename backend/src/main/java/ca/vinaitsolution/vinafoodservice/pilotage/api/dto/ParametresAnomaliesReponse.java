package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;

/** Paramètres des anomalies du tenant et leur version (ETag). */
public record ParametresAnomaliesReponse(List<ReglageAnomalieReponse> reglages, long version) {

    /** Réglage d'un type : activation, seuil et fenêtre avec leurs unités et bornes. */
    public record ReglageAnomalieReponse(String type, boolean actif, BorneAnomalieReponse seuil, BorneAnomalieReponse fenetre) {
    }

    /** Valeur réglée, unité (SANS_OBJET : non réglable) et bornes. */
    public record BorneAnomalieReponse(int valeur, String unite, int minimum, int maximum, int parDefaut) {
    }
}
