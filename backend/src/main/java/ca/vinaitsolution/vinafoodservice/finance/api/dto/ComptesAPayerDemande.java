package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Filtres des comptes à payer : exercice, site, page. */
public record ComptesAPayerDemande(Integer exercice, UUID siteId, Integer page, Integer taille) {
}
