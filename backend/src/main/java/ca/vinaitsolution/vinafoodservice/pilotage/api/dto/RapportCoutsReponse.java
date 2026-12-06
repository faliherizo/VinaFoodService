package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;

/** Rapport de coûts (EF-13 à EF-16) : paramètres retenus, total, page des lignes et facteurs publiés. */
public record RapportCoutsReponse(String rapport, String periodicite, String axe, PeriodeReponse periodeA, PeriodeReponse periodeB,
                                  LigneRapportReponse total, PageReponse<LigneRapportReponse> lignes, ExplicationReponse explication) {
}
