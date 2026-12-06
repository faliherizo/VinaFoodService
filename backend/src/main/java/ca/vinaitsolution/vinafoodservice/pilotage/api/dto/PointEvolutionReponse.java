package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Total d'une période de l'évolution. */
public record PointEvolutionReponse(LocalDate debut, LocalDate fin, BigDecimal montant, BigDecimal quantite, BigDecimal coutUnitaire,
                                    boolean partiel) {
}
