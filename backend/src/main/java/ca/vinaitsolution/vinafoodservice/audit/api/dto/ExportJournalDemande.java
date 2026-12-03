package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.LocalDate;

/** Export de preuve d'une période (CA-5) : début, fin (au plus 366 jours), format CSV ou JSON. */
public record ExportJournalDemande(LocalDate debut, LocalDate fin, String format) {
}
