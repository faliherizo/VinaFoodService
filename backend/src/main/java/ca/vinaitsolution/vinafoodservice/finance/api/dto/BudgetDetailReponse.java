package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** Budget, montants mensuels courants et approuvés (nuls si aucun), révisions de la plus récente à la plus ancienne. */
public record BudgetDetailReponse(BudgetReponse budget, List<BigDecimal> montants, List<BigDecimal> montantsApprouves,
                                  List<RevisionBudgetReponse> revisions) {
}
