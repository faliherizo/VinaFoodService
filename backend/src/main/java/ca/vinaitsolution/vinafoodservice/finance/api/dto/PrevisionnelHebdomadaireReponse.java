package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Prévisionnel hebdomadaire des six semaines finissant à la semaine demandée (EF-53). */
public record PrevisionnelHebdomadaireReponse(LocalDate du, LocalDate au, UUID siteId, boolean estModifiable,
                                              List<SemainePrevisionnelleReponse> semaines) {
}
