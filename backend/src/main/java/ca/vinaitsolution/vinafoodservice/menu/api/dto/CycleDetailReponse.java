package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Cycle, ses journées d'exception, sa version (aussi en {@code ETag}), ses repas composés et l'état de sa validation. */
public record CycleDetailReponse(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat,
                                 List<JourneeExceptionReponse> exceptions, long version, List<RepasReponse> repas,
                                 ValidationReponse validation) {
}
