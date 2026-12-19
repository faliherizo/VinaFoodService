package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatSimule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypesOffertsAuRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Lecture de la popularité observée d'une simulation (VF-42, ADR 0170) : les types de plat des mets lus (bottin), puis la popularité
 * de chaque configuration (jour, type de repas, types de plat offerts) atteinte par la référence ou après un remplacement, lue une
 * seule fois. Seules les popularités estimées servent la répartition ; les autres repas restent à parts égales.
 */
public record LectureRepartition(PopularitesMenu popularites, MetsMenu mets) {

    /** Configurations lues au plus : la borne du port publié de la popularité (un refus explicite au-delà, jamais un calcul partiel). */
    public static final int CONFIGURATIONS_MAX = 500;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    /** Repas du scénario répartis par la popularité observée et au repli des parts égales. */
    public record Comptes(int parPopularite, int partsEgales) {
    }

    public LectureRepartition {
        Objects.requireNonNull(popularites, "popularites");
        Objects.requireNonNull(mets, "mets");
    }

    /** @throws SimulationTropVaste au-delà de {@value #CONFIGURATIONS_MAX} configurations à estimer */
    public RepartitionObservee lire(LocataireId locataire, SiteId site, Scenario scenario) {
        Set<RecetteId> connus = scenario.connus();
        Map<RecetteId, TypePlatId> types = new HashMap<>();
        if (!connus.isEmpty()) {
            mets.actifs(locataire, connus).forEach((recette, vue) -> type(vue).ifPresent(type -> types.put(recette, type)));
        }
        RepartitionObservee typee = new RepartitionObservee(types, Map.of());
        Set<TypesOffertsAuRepas> configurations = new LinkedHashSet<>();
        etats(scenario.cycle(), scenario.variations()).forEach(etat -> etat.choix().forEach((repas, choix) ->
                typee.configuration(repas, choix).ifPresent(configurations::add)));
        if (configurations.size() > CONFIGURATIONS_MAX) {
            throw new SimulationTropVaste();
        }
        return new RepartitionObservee(types, parts(locataire, site, List.copyOf(configurations)));
    }

    /** Scénario à répartir : cycle simulé, variations et mets connus du bottin (version active chiffrée). */
    public record Scenario(DonneesSimulation.Cycle cycle, Variations variations, Set<RecetteId> connus) {

        public Scenario {
            Objects.requireNonNull(cycle, "cycle");
            Objects.requireNonNull(variations, "variations");
            connus = Set.copyOf(connus);
        }
    }

    /** Comptes des repas du scénario (après toutes les variations) selon l'origine de leur répartition. */
    public static Comptes compter(RepartitionObservee repartition, DonneesSimulation.Cycle cycle, Variations variations) {
        List<EtatSimule> etats = etats(cycle, variations);
        int parPopularite = 0;
        int partsEgales = 0;
        for (Map.Entry<RepasDate, List<RecetteId>> repas : etats.getLast().choix().entrySet()) {
            boolean observee = repartition.base(repas.getKey(), repas.getValue()).parPopularite();
            parPopularite += observee ? 1 : 0;
            partsEgales += observee ? 0 : 1;
        }
        return new Comptes(parPopularite, partsEgales);
    }

    private Map<TypesOffertsAuRepas, Map<TypePlatId, BigDecimal>> parts(LocataireId locataire, SiteId site,
                                                                       List<TypesOffertsAuRepas> configurations) {
        if (configurations.isEmpty()) {
            return Map.of();
        }
        List<PopulariteRepasVue> lues = popularites.popularites(locataire, site, configurations.stream()
                .map(configuration -> new PopularitesMenu.RepasAEstimer(configuration.repas().repas(), configuration.repas().date(),
                        configuration.types())).toList());
        Map<TypesOffertsAuRepas, Map<TypePlatId, BigDecimal>> parts = new HashMap<>();
        for (int rang = 0; rang < configurations.size(); rang++) {
            PopulariteRepasVue lue = lues.get(rang);
            if (lue.estimation().estimee() && !lue.parts().isEmpty()) {
                Map<TypePlatId, BigDecimal> fractions = new HashMap<>();
                lue.parts().forEach((type, pourcentage) -> fractions.put(type, pourcentage.divide(CENT, MathContext.DECIMAL128)));
                parts.put(configurations.get(rang), fractions);
            }
        }
        return parts;
    }

    private static Optional<TypePlatId> type(MetsVue vue) {
        return Optional.ofNullable(vue.typePlatId()).map(TypePlatId::new);
    }

    /** L'état initial puis l'état après chaque remplacement : seuls les remplacements changent les choix. */
    static List<EtatSimule> etats(DonneesSimulation.Cycle cycle, Variations variations) {
        List<EtatSimule> etats = new ArrayList<>();
        EtatSimule etat = EtatSimule.initial(cycle);
        etats.add(etat);
        for (Variation variation : variations.liste()) {
            if (variation instanceof RemplacementMets) {
                etat = etat.avec(variation);
                etats.add(etat);
            }
        }
        return etats;
    }
}
