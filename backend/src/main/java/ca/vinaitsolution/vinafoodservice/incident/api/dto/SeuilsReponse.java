package ca.vinaitsolution.vinafoodservice.incident.api.dto;

/**
 * Règles de détection appliquées (ADR 0196), leurs bornes, leur version (à renvoyer en {@code If-Match}) et si ce sont celles de la
 * plateforme.
 */
public record SeuilsReponse(RegleDetectionAppliquee echecsAuthentification, RegleDetectionAppliquee exports, BornesDetection bornes,
                            long version, boolean estParDefaut) {

    /** Seuil et fenêtre en minutes d'une règle. */
    public record RegleDetectionAppliquee(int seuil, long fenetreMinutes) {
    }

    /** Bornes communes aux deux règles. */
    public record BornesDetection(int seuilMaximum, long fenetreMinimaleMinutes, long fenetreMaximaleMinutes) {
    }
}
