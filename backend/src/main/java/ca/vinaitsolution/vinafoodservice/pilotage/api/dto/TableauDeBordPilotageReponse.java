package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Tableau de bord d'un profil (EF-60) : profil affiché (nul sans profil offert), profils offerts, période et période comparée du
 * profil, site affiché, sites lisibles et indicateurs dans l'ordre de la composition du tenant.
 */
public record TableauDeBordPilotageReponse(String profil, List<String> profils, PeriodeReponse periode, PeriodeReponse periodeComparee,
                                           UUID siteId, List<SitePilotageReponse> sites, List<IndicateurTableauReponse> indicateurs) {
}
