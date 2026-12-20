package ca.vinaitsolution.vinafoodservice.finance.domaine.service;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.MontantsServis;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.StatutBudget;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Consommation d'un budget au jour (EF-51, EF-52 ; ADR 0104, 0159) : budget annuel approuvé, budget au jour (mois au prorata de leurs
 * jours écoulés), engagé, réalisé, solde à payer, disponible (budget annuel moins réalisé et engagé) et écart du réalisé au budget au
 * jour, en pourcentage, que les seuils du tenant classent. Chaque montant est un facteur publié.
 */
public final class ConsommationBudget {

    private static final BigDecimal CENT = new BigDecimal("100");
    private static final int DECIMALES_ECART = 1;

    private ConsommationBudget() {
    }

    /** Exercice mesuré, jour de la mesure et seuils du tenant. */
    public record Mesure(Exercice exercice, LocalDate aujourdhui, SeuilsBudget seuils) {

        public Mesure {
            Objects.requireNonNull(exercice, "exercice");
            Objects.requireNonNull(aujourdhui, "aujourdhui");
            Objects.requireNonNull(seuils, "seuils");
        }
    }

    /** Résultat publié : chaque montant, l'écart (absent sans budget au jour) et le statut. */
    public record Consommation(BigDecimal budgetAnnuel, BigDecimal budgetAuJour, Cumuls cumuls, BigDecimal disponible,
                               Optional<BigDecimal> ecart, StatutBudget statut) {

        public Consommation {
            Objects.requireNonNull(budgetAnnuel, "budgetAnnuel");
            Objects.requireNonNull(budgetAuJour, "budgetAuJour");
            Objects.requireNonNull(cumuls, "cumuls");
            Objects.requireNonNull(disponible, "disponible");
            Objects.requireNonNull(ecart, "ecart");
            Objects.requireNonNull(statut, "statut");
        }

        public boolean aUnBudget() {
            return statut != StatutBudget.SANS_BUDGET;
        }
    }

    /** Consommation d'un site : sans révision approuvée, statut {@code SANS_BUDGET} et budget nul. */
    public static Consommation site(Optional<RepartitionBudget> approuve, Cumuls cumuls, Mesure mesure) {
        return site(approuve.map(montants -> List.of(new MontantsServis(montants, PeriodeService.exercice(mesure.exercice()))))
                .orElse(List.of()), cumuls, mesure);
    }

    /**
     * Consommation d'un site servi par un ou plusieurs prestataires (ADR 0173) : la somme des budgets approuvés, chacun mesuré sur sa
     * période de service ; sans budget approuvé, statut {@code SANS_BUDGET} et budget nul.
     */
    public static Consommation site(List<MontantsServis> approuves, Cumuls cumuls, Mesure mesure) {
        BigDecimal annuel = approuves.stream().map(MontantsServis::annuel).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        BigDecimal auJour = approuves.stream().map(montants -> auJour(montants, mesure)).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return mesurer(new Montants(annuel, auJour, cumuls), !approuves.isEmpty(), mesure.seuils());
    }

    /** Consommation de l'ensemble : sommes des sites ; sans budget si aucun site n'en a. */
    public static Consommation ensemble(List<Consommation> sites, SeuilsBudget seuils) {
        Montants somme = sites.stream().map(site -> new Montants(site.budgetAnnuel(), site.budgetAuJour(), site.cumuls()))
                .reduce(new Montants(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), Cumuls.AUCUN), Montants::plus);
        return mesurer(somme, sites.stream().anyMatch(Consommation::aUnBudget), seuils);
    }

    /** Part de l'exercice écoulée au jour, en pourcentage (0 avant l'exercice, 100 après), au dixième. */
    public static BigDecimal partEcoulee(Exercice exercice, LocalDate aujourdhui) {
        long jours = ChronoUnit.DAYS.between(exercice.du(), exercice.au()) + 1;
        long ecoules = Math.clamp(ChronoUnit.DAYS.between(exercice.du(), aujourdhui) + 1, 0, jours);
        return BigDecimal.valueOf(ecoules).multiply(CENT).divide(BigDecimal.valueOf(jours), DECIMALES_ECART, RoundingMode.HALF_UP);
    }

    private static BigDecimal auJour(MontantsServis montants, Mesure mesure) {
        Exercice exercice = mesure.exercice();
        if (mesure.aujourdhui().isBefore(exercice.du())) {
            return BigDecimal.ZERO.setScale(2);
        }
        LocalDate fin = mesure.aujourdhui().isAfter(exercice.au()) ? exercice.au() : mesure.aujourdhui();
        return montants.pour(exercice, exercice.du(), fin);
    }

    private record Montants(BigDecimal annuel, BigDecimal auJour, Cumuls cumuls) {

        Montants plus(Montants autres) {
            return new Montants(annuel.add(autres.annuel), auJour.add(autres.auJour), cumuls.plus(autres.cumuls));
        }
    }

    private static Consommation mesurer(Montants montants, boolean aUnBudget, SeuilsBudget seuils) {
        Cumuls cumuls = montants.cumuls();
        BigDecimal disponible = montants.annuel().subtract(cumuls.realise()).subtract(cumuls.engage());
        Optional<BigDecimal> ecart = Optional.of(montants.auJour()).filter(budget -> aUnBudget && budget.signum() > 0)
                .map(budget -> cumuls.realise().subtract(budget).multiply(CENT).divide(budget, DECIMALES_ECART, RoundingMode.HALF_UP));
        StatutBudget statut = aUnBudget ? seuils.statut(ecart) : StatutBudget.SANS_BUDGET;
        return new Consommation(montants.annuel(), montants.auJour(), cumuls, disponible, ecart, statut);
    }
}
