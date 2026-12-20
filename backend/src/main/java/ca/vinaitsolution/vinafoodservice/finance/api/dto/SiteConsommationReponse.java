package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Consommation du budget d'un site (ADR 0104) : site, prestataire et budget (nuls si aucun), puis budget annuel et au jour, réalisé,
 * engagé, à payer, débours, disponible, écart en % (nul sans budget au jour) et statut. À plat, comme la ligne du tableau qui l'affiche ;
 * le budget est la somme des budgets du site, chaque prestataire a sa part sur sa période, et les écritures qu'aucune période ne couvre
 * sont « non attribuées » (ADR 0173).
 */
public record SiteConsommationReponse(UUID siteId, String siteCode, String siteNom, UUID prestataireId, String prestataireNom,
                                      UUID budgetId, String etatBudget, BigDecimal budgetAnnuel, BigDecimal budgetAuJour,
                                      BigDecimal realise, BigDecimal engage, BigDecimal aPayer, BigDecimal debours, BigDecimal disponible,
                                      BigDecimal ecartPourcentage, String statut, List<PartPrestataireReponse> parts,
                                      BigDecimal nonAttribueRealise, BigDecimal nonAttribueEngage) {
}
