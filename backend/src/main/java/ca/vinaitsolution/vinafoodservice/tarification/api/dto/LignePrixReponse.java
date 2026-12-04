package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Ligne d'une liste de prix : la saisie, l'article reconnu (nul pour une ligne en erreur), l'ancien et le nouveau prix, la variation
 * en %, le statut, les erreurs et le motif d'un rejet.
 */
public record LignePrixReponse(int numero, String codeProduit, String prixSaisi, UUID articleId, UUID denreeId, String designation,
                               String format, BigDecimal ancienPrix, BigDecimal prix, BigDecimal variation, String statut,
                               List<ErreurLigneReponse> erreurs, String motif) {
}
