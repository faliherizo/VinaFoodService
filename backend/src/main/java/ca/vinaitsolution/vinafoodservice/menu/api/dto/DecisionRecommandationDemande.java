package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;

/**
 * Décision sur une proposition (VF-19) : stratégie, clé, date et horizon de la lecture ; {@code decision} : ACCEPTEE ou REFUSEE ;
 * motif exigé pour un refus.
 */
public record DecisionRecommandationDemande(String strategie, String cle, String decision, String motif, LocalDate date,
                                            Integer horizonJours) {
}
