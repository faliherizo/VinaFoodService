package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Page des correspondances comptables, filtrée au besoin sur un type ({@code CENTRE_COUTS}, {@code FOURNISSEUR}, {@code ARTICLE}). */
public record PageCorrespondancesComptablesDemande(String type, Integer page, Integer taille) {
}
