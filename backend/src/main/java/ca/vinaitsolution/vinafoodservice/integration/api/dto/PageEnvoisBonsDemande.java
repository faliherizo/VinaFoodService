package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Page des envois de bons, filtrée au besoin sur un état ({@code EN_ATTENTE}, {@code ENVOYE}, {@code ABANDONNE}, {@code RETIRE}). */
public record PageEnvoisBonsDemande(String etat, Integer page, Integer taille) {
}
