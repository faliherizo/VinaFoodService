package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record CeduleReponse(UUID id, UUID siteId, int joursPresents, int joursAbsents, LocalDate premiereArrivee) {
}
