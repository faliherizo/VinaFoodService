package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CycleDetailReponse(UUID id, UUID siteId, String nom, int dureeJours, LocalDate debut, String etat,
                                 List<JourneeExceptionReponse> exceptions) {
}
