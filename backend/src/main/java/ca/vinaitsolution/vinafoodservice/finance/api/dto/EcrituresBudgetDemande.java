package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Filtres du journal des écritures : exercice, site, nature, page. */
public record EcrituresBudgetDemande(Integer exercice, UUID siteId, String nature, Integer page, Integer taille) {
}
