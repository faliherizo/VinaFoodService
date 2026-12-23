package ca.vinaitsolution.vinafoodservice.incident.api.dto;

/** Règles de détection saisies (ADR 0196) : échecs d'authentification et exports, chacune un seuil et une fenêtre en minutes. */
public record SeuilsDemande(RegleDetectionSaisie echecsAuthentification, RegleDetectionSaisie exports) {

    /** Seuil (nombre d'entrées au-delà duquel un événement s'ouvre) et fenêtre en minutes. */
    public record RegleDetectionSaisie(Integer seuil, Integer fenetreMinutes) {
    }
}
