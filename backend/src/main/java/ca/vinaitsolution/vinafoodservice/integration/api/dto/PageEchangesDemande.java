package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/** Page du journal d'échanges, filtrée au besoin sur un fournisseur. */
public record PageEchangesDemande(UUID fournisseur, Integer page, Integer taille) {
}
