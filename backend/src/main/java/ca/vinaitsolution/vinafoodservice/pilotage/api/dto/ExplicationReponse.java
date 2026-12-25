package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.LocalDate;

/**
 * Facteurs publiés du rapport (ADR 0104, 0128) ; repas dont la production, exclue des calculs, est écartée (VF-39) ; jours de site
 * comptés en présences prévues faute de présences réelles (coût par convive, VF-51, ADR 0179) ; tranches de prestataire lues avec
 * attribution des faits au prestataire en vigueur à leur date, 0 sans attribution (VF-98, ADR 0207).
 */
public record ExplicationReponse(String methode, LocalDate dateReferenceA, LocalDate dateReferenceB, int metsNonChiffres,
                                 int pertesNonValorisees, int repasExclus, int joursPresencesPrevues, int tranches) {
}
