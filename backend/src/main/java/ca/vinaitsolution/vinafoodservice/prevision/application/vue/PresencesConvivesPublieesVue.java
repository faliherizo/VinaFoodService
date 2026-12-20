package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

/** Présences d'un site sur une période (VF-51) : réelles saisies, prévues des jours sans présence réelle, nombre de ces jours. */
public record PresencesConvivesPublieesVue(long reelles, long prevues, int joursPrevus) {
}
