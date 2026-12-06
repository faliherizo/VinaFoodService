package ca.vinaitsolution.vinafoodservice.finance.api.dto;

/** Réponse du fournisseur à une demande émise : acceptée, ou refusée avec son motif. */
public record ReponseFournisseurDemande(Boolean acceptee, String motif) {
}
