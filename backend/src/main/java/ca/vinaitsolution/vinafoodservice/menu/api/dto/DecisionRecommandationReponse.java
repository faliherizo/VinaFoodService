package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Décision enregistrée sur une recommandation (ADR 0143), telle que présentée ; {@code decidePar} : sujet de la personne. */
public record DecisionRecommandationReponse(UUID id, String strategie, String decision, int jour, UUID typeRepasId, LocalDate date,
                                            UUID remplaceId, String remplaceNom, UUID proposeId, String proposeNom, UUID surplusId,
                                            String motif, List<FacteurRecommandationReponse> facteurs, long versionCycle, String decidePar,
                                            Instant decideLe) {
}
