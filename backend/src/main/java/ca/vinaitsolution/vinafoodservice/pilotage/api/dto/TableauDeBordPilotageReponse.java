package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Tableau de bord d'un profil (EF-60) : profil affiché (nul sans profil offert), profils offerts, période et période comparée du
 * profil, site affiché, sites lisibles, indicateurs dans l'ordre de la composition, et nom du profil du tenant qui donne cette
 * composition (nul : composition par défaut, VF-52).
 */
public record TableauDeBordPilotageReponse(String profil, List<String> profils, PeriodeReponse periode, PeriodeReponse periodeComparee,
                                           UUID siteId, List<SitePilotageReponse> sites, List<IndicateurTableauReponse> indicateurs,
                                           String composition) {
}
