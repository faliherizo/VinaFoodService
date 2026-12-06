package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Filtres des budgets : exercice, site, état, page. */
public record BudgetsDemande(Integer exercice, UUID siteId, String etat, Integer page, Integer taille) {
}
