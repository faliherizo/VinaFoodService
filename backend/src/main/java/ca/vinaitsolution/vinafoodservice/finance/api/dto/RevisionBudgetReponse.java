package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Révision d'un budget : auteur et approbateur (nul tant qu'elle n'est pas approuvée). */
public record RevisionBudgetReponse(int numero, BigDecimal montantAnnuel, String saisiePar, Instant saisieLe, String approuveePar,
                                    Instant approuveeLe) {
}
