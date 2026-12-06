package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Filtres de la consommation des budgets : exercice, site, prestataire, fréquence des périodes. */
public record ConsommationBudgetDemande(Integer exercice, UUID siteId, UUID prestataireId, String frequence) {
}
