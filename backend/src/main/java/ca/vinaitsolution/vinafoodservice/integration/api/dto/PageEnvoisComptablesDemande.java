package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Page de la boîte d'envoi comptable, filtrée au besoin sur un état ({@code EN_ATTENTE}, {@code ENVOYE}, {@code ABANDONNE}). */
public record PageEnvoisComptablesDemande(String etat, Integer page, Integer taille) {
}
