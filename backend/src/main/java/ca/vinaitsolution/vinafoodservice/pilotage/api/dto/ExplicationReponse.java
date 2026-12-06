package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.LocalDate;

/** Facteurs publiés du rapport (ADR 0104, 0128). */
public record ExplicationReponse(String methode, LocalDate dateReferenceA, LocalDate dateReferenceB, int metsNonChiffres,
                                 int pertesNonValorisees) {
}
