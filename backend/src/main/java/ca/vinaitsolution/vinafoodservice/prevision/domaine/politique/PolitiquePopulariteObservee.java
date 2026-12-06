package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ObservationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PartPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourcePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Stratégie {@code parts-observees} (VF-17, ADR 0126) : parmi les services du même repas sur le site qui offraient <strong>les mêmes
 * types de plat</strong>, ceux de la même saison et avec les mêmes contingents présents ; la part d'un type est la moyenne de ses
 * parts quotidiennes, l'intervalle s'étend d'un écart type. Avec moins d'observations que le minimum, elle relâche d'abord les
 * contingents (et leurs cédules), puis la saison, et le dit ; les autres choix et le site ne se relâchent jamais.
 */
public final class PolitiquePopulariteObservee implements PolitiquePopularite {

    private static final MathContext PRECISION = MathContext.DECIMAL64;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final int DECIMALES = 1;
    private static final Comparator<PartPopularite> ORDRE = Comparator.comparing(PartPopularite::pourcentage).reversed()
            .thenComparing(PartPopularite::type);

    /** Critères appliqués à un palier : saison et contingents retenus ou relâchés. */
    private record Palier(boolean saison, boolean contingents) {
    }

    private static final List<Palier> PALIERS = List.of(new Palier(true, true), new Palier(true, false), new Palier(false, false));

    @Override
    public CodeStrategiePopularite code() {
        return CodeStrategiePopularite.PARTS_OBSERVEES;
    }

    @Override
    public EstimationPopularite estimer(ContextePopularite contexte) {
        List<ObservationPopularite> memesChoix = contexte.historique().observations().stream()
                .filter(observation -> observation.configuration().equals(contexte.configuration())).toList();
        for (Palier palier : PALIERS) {
            List<ObservationPopularite> retenues = memesChoix.stream().filter(critere(contexte, palier)).toList();
            if (retenues.size() >= contexte.reglage().minimum().valeur()) {
                return new EstimationPopularite(code(), true, palier != PALIERS.getFirst(), retenues.size(),
                        parts(contexte, retenues), facteurs(contexte, palier, retenues.size()));
            }
        }
        return new EstimationPopularite(code(), false, true, memesChoix.size(), List.of(),
                facteurs(contexte, PALIERS.getLast(), memesChoix.size()));
    }

    private static Predicate<ObservationPopularite> critere(ContextePopularite contexte, Palier palier) {
        return observation -> (!palier.saison() || contexte.reglage().saison().memeSaison(contexte.jour(), observation.jour()))
                && (!palier.contingents() || observation.contingents().equals(contexte.presences().contingents()));
    }

    private static List<PartPopularite> parts(ContextePopularite contexte, List<ObservationPopularite> retenues) {
        return contexte.configuration().liste().stream().map(type -> part(type, retenues)).sorted(ORDRE).toList();
    }

    private static PartPopularite part(TypePlatId type, List<ObservationPopularite> retenues) {
        List<BigDecimal> parts = retenues.stream().map(observation -> observation.part(type)).toList();
        BigDecimal moyenne = moyenne(parts);
        BigDecimal ecartType = moyenne(parts.stream().map(part -> part.subtract(moyenne).pow(2)).toList()).sqrt(PRECISION);
        return new PartPopularite(type, pourcentage(moyenne), pourcentage(moyenne.subtract(ecartType).max(BigDecimal.ZERO)),
                pourcentage(moyenne.add(ecartType).min(BigDecimal.ONE)));
    }

    private static List<FacteurPopularite> facteurs(ContextePopularite contexte, Palier palier, int observations) {
        LocalDate jour = contexte.jour();
        List<FacteurPopularite> facteurs = new ArrayList<>();
        facteurs.add(new FacteurPopularite(SourcePopularite.AUTRES_CHOIX, true,
                contexte.configuration().liste().stream().map(type -> type.valeur().toString()).toList()));
        facteurs.add(new FacteurPopularite(SourcePopularite.SITE, true, List.of(contexte.site().valeur().toString())));
        facteurs.add(new FacteurPopularite(SourcePopularite.SAISON, palier.saison(),
                List.of(moisJour(contexte.reglage().saison().debut(jour)), moisJour(contexte.reglage().saison().fin(jour)))));
        facteurs.add(new FacteurPopularite(SourcePopularite.CONTINGENT, palier.contingents(), contexte.presences().noms()));
        facteurs.add(new FacteurPopularite(SourcePopularite.CEDULE, palier.contingents(), contexte.presences().cedules()));
        facteurs.add(new FacteurPopularite(SourcePopularite.HISTORIQUE, true,
                List.of(contexte.historique().du().toString(), contexte.historique().au().toString())));
        facteurs.add(new FacteurPopularite(SourcePopularite.OBSERVATIONS, true, List.of(String.valueOf(observations))));
        return List.copyOf(facteurs);
    }

    private static String moisJour(LocalDate jour) {
        return String.format("%02d-%02d", jour.getMonthValue(), jour.getDayOfMonth());
    }

    private static BigDecimal moyenne(List<BigDecimal> valeurs) {
        return valeurs.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(valeurs.size()), PRECISION);
    }

    private static BigDecimal pourcentage(BigDecimal fraction) {
        return fraction.multiply(CENT).setScale(DECIMALES, RoundingMode.HALF_UP);
    }
}
