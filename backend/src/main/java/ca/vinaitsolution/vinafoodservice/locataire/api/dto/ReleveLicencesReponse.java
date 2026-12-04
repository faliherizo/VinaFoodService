package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** Relevé quotidien des licences (ENF-16) : jour du relevé (fuseau du tenant), utilisateurs actifs, sites actifs, instant du relevé. */
public record ReleveLicencesReponse(LocalDate jour, long utilisateursActifs, long sitesActifs, Instant releveLe) {
}
