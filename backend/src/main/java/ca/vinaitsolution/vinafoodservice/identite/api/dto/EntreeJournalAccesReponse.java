package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.time.Instant;

/** Entrée du journal des accès. */
public record EntreeJournalAccesReponse(Instant horodatage, String nature, String sujet, String methode, String origine, String detail) {
}
