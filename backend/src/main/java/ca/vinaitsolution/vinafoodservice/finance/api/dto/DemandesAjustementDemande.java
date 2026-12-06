package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Filtres des demandes de crédit et de charge : état, fournisseur, page. */
public record DemandesAjustementDemande(String etat, UUID fournisseurId, Integer page, Integer taille) {
}
