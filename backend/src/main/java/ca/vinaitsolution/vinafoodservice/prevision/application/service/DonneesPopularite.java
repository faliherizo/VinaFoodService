package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentPresentVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.JourPresenceVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.DemandePopulariteTropVaste;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.HistoriquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ObservationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresencesReference;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourcePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Services observés d'un site, chargés une fois pour plusieurs repas à estimer (VF-17) : portions servies de la production
 * regroupées par repas et par type de plat (un mets sans type n'est pas un plat principal : ignoré), contingents présents chaque
 * jour. La fenêtre d'un jour de référence s'achève la veille de ce jour, ou hier pour un jour futur (aucun service n'est encore
 * observé au-delà). Les services d'un repas dont la production est exclue des calculs (VF-39) sont écartés, et leur nombre publié.
 */
public final class DonneesPopularite {

    private final Cible cible;
    private final LocalDate aujourdhui;
    private final Map<TypeRepasId, List<ObservationPopularite>> observations;
    private final Map<LocalDate, List<ContingentPresentVue>> presents;
    private final SourcesPopularite sources;
    private final Map<LocalDate, PresencesReference> references = new HashMap<>();
    private final Map<TypeRepasId, Set<LocalDate>> ecartes;

    /** Tenant, site, réglage et repas visés. */
    public record Cible(LocataireId locataire, SiteId site, ParametresPopularite.Reglage reglage, Set<TypeRepasId> typesRepas) {

        public Cible {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(reglage, "reglage");
            typesRepas = Set.copyOf(typesRepas);
        }
    }

    private DonneesPopularite(Cible cible, LocalDate aujourdhui, SourcesPopularite sources, Lus lus) {
        this.cible = cible;
        this.aujourdhui = aujourdhui;
        this.sources = sources;
        this.observations = lus.observations();
        this.presents = lus.presents();
        this.ecartes = lus.ecartes();
    }

    private record Lus(Map<TypeRepasId, List<ObservationPopularite>> observations, Map<LocalDate, List<ContingentPresentVue>> presents,
                       Map<TypeRepasId, Set<LocalDate>> ecartes) {
    }

    /** Charge les services observés qui couvrent les fenêtres de tous les jours de référence demandés. */
    public static DonneesPopularite charger(SourcesPopularite sources, Cible cible, Collection<LocalDate> jours, LocalDate aujourdhui) {
        LocalDate dernier = jours.stream().max(Comparator.naturalOrder()).orElse(aujourdhui);
        LocalDate du = jours.stream().map(jour -> debut(fin(jour, aujourdhui), cible.reglage())).min(Comparator.naturalOrder())
                .orElse(aujourdhui);
        LocalDate au = jours.stream().map(jour -> fin(jour, aujourdhui)).max(Comparator.naturalOrder()).orElse(aujourdhui);
        Map<LocalDate, List<ContingentPresentVue>> presents = sources.cedules().presences(cible.locataire(),
                cible.site().valeur().toString(), du, dernier).stream()
                .collect(Collectors.toMap(JourPresenceVue::jour, JourPresenceVue::contingents));
        List<PortionServieVue> lues = sources.portions().servies(cible.locataire(),
                new PortionsServies.Demande(cible.site(), du, au, cible.typesRepas()));
        ExclusionsRepas exclusions = ExclusionsRepas.lire(sources.exclusions(), new ExclusionsRepas.Cible(cible.locataire(), cible.site()),
                du, au);
        Map<TypeRepasId, Set<LocalDate>> ecartes = lues.stream().filter(portion -> exclue(exclusions, portion))
                .collect(Collectors.groupingBy(PortionServieVue::typeRepas, Collectors.mapping(PortionServieVue::jour, Collectors.toSet())));
        List<PortionServieVue> servies = lues.stream().filter(portion -> !exclue(exclusions, portion)).toList();
        Map<RecetteId, TypePlatId> types = types(sources, cible.locataire(), servies);
        return new DonneesPopularite(cible, aujourdhui, sources, new Lus(regrouper(servies, types, presents), presents, ecartes));
    }

    private static boolean exclue(ExclusionsRepas exclusions, PortionServieVue portion) {
        return exclusions.productionExclue(portion.jour(), portion.typeRepas().valeur());
    }

    /** Estime la popularité d'un repas par la stratégie donnée. */
    public EstimationPopularite estimer(PolitiquePopularite strategie, LocalDate jour, TypeRepasId typeRepas,
                                        ChoixOfferts configuration) {
        LocalDate au = fin(jour, aujourdhui);
        LocalDate du = debut(au, cible.reglage());
        EstimationPopularite estimation = strategie.estimer(new ContextePopularite(cible.site(), jour, configuration, reference(jour),
                new HistoriquePopularite(du, au, observees(typeRepas, jour)),
                new ContextePopularite.Reglage(cible.reglage().saison(), cible.reglage().minimum())));
        long ecartesFenetre = ecartes.getOrDefault(typeRepas, Set.of()).stream()
                .filter(ecarte -> !ecarte.isBefore(du) && !ecarte.isAfter(au)).count();
        return ecartesFenetre == 0 ? estimation : estimation.avec(new FacteurPopularite(SourcePopularite.EXCLUSIONS, true,
                List.of(Long.toString(ecartesFenetre))));
    }

    /** Configurations observées pour ce repas dans la fenêtre du jour : la plus fréquente d'abord, puis la plus large. */
    public Map<ChoixOfferts, Integer> configurations(TypeRepasId typeRepas, LocalDate jour) {
        Map<ChoixOfferts, Integer> comptes = new TreeMap<>(Comparator.comparing(ChoixOfferts::toString));
        observees(typeRepas, jour).forEach(observation -> comptes.merge(observation.configuration(), 1, Integer::sum));
        Map<ChoixOfferts, Integer> ordonnees = new LinkedHashMap<>();
        comptes.entrySet().stream().sorted(Map.Entry.<ChoixOfferts, Integer>comparingByValue().reversed()
                        .thenComparing(entree -> -entree.getKey().types().size()))
                .forEachOrdered(entree -> ordonnees.put(entree.getKey(), entree.getValue()));
        return ordonnees;
    }

    /** Dernier jour observable pour un jour de référence. */
    public static LocalDate fin(LocalDate jour, LocalDate aujourdhui) {
        return (jour.isAfter(aujourdhui) ? aujourdhui : jour).minusDays(1);
    }

    private static LocalDate debut(LocalDate fin, ParametresPopularite.Reglage reglage) {
        return fin.minusDays(reglage.fenetre().valeur() - 1L);
    }

    private List<ObservationPopularite> observees(TypeRepasId typeRepas, LocalDate jour) {
        LocalDate au = fin(jour, aujourdhui);
        LocalDate du = debut(au, cible.reglage());
        return observations.getOrDefault(typeRepas, List.of()).stream()
                .filter(observation -> !observation.jour().isBefore(du) && !observation.jour().isAfter(au)).toList();
    }

    private PresencesReference reference(LocalDate jour) {
        return references.computeIfAbsent(jour, this::lireReference);
    }

    private PresencesReference lireReference(LocalDate jour) {
        List<ContingentPresentVue> contingents = presents.getOrDefault(jour, List.of());
        Set<UUID> ids = contingents.stream().map(ContingentPresentVue::id).collect(Collectors.toSet());
        List<String> cedules = sources.cedules().rotations(cible.locataire(), cible.site().valeur().toString(), jour).stream()
                .filter(rotation -> ids.contains(rotation.contingentId()))
                .map(rotation -> rotation.joursPresents() + "-" + rotation.joursAbsents()).toList();
        return new PresencesReference(ids.stream().map(ContingentId::new).collect(Collectors.toSet()),
                contingents.stream().map(ContingentPresentVue::nom).toList(), cedules);
    }

    private static Map<RecetteId, TypePlatId> types(SourcesPopularite sources, LocataireId locataire, List<PortionServieVue> servies) {
        Set<RecetteId> recettes = servies.stream().map(PortionServieVue::recette).collect(Collectors.toSet());
        if (recettes.size() > TypesMets.METS_MAX) {
            throw new DemandePopulariteTropVaste();
        }
        return recettes.isEmpty() ? Map.of() : sources.types().types(locataire, recettes);
    }

    private static Map<TypeRepasId, List<ObservationPopularite>> regrouper(List<PortionServieVue> servies,
                                                                           Map<RecetteId, TypePlatId> types,
                                                                           Map<LocalDate, List<ContingentPresentVue>> presents) {
        Map<TypeRepasId, Map<LocalDate, Map<TypePlatId, BigDecimal>>> parRepas = new TreeMap<>(Comparator.comparing(TypeRepasId::valeur));
        servies.stream().filter(portion -> types.containsKey(portion.recette())).forEach(portion -> parRepas
                .computeIfAbsent(portion.typeRepas(), type -> new TreeMap<>())
                .computeIfAbsent(portion.jour(), jour -> new HashMap<>())
                .merge(types.get(portion.recette()), portion.servies(), BigDecimal::add));
        return parRepas.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, repas -> repas.getValue().entrySet().stream()
                .filter(jour -> jour.getValue().values().stream().anyMatch(portions -> portions.signum() > 0))
                .map(jour -> new ObservationPopularite(jour.getKey(), jour.getValue(), contingents(presents.get(jour.getKey()))))
                .toList()));
    }

    private static Set<ContingentId> contingents(List<ContingentPresentVue> presents) {
        return presents == null ? Set.of() : presents.stream().map(ContingentPresentVue::id).map(ContingentId::new)
                .collect(Collectors.toSet());
    }
}
