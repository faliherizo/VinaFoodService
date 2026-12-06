package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Prévisionnel hebdomadaire et réel (EF-52) de six semaines : pour chaque semaine, le prévisionnel retenu (saisi par le prestataire,
 * sinon calculé), le calculé et ses facteurs, le saisi et le réalisé. Modifiable pour un seul site où la personne saisit le prévisionnel.
 */
public record PrevisionnelHebdomadaireVue(LocalDate du, LocalDate au, Optional<UUID> siteId, boolean estModifiable,
                                          List<SemainePrevisionnelleVue> semaines) {

    /** Semaine, prévisionnel retenu, calculé, saisi, réalisé et facteurs du calcul. */
    public record SemainePrevisionnelleVue(SemaineIso semaine, Montants montants, Optional<BigDecimal> saisi,
                                           CalculPrevisionnel.Facteurs facteurs) {
    }

    /** Prévisionnel retenu, calculé et réalisé de la semaine. */
    public record Montants(BigDecimal previsionnel, BigDecimal calcule, BigDecimal realise) {
    }
}
