package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Scénario enregistré : nom, période, nombre de variations, sujet de son auteur et instant. */
public record ScenarioResumeReponse(UUID id, String nom, LocalDate du, int jours, int variations, String creePar, Instant creeLe) {
}
