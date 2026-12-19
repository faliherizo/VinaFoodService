package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresenceContingentVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ProductionObserveeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.SimulationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.SimulateurScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IngredientParPortion;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TauxPertes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Simulation d'un scénario sur un cycle (VF-20, EF-28 ; ADR 0104, 0151) : lit, bornées, les sources publiées par les autres modules
 * — chiffrage des mets de la période et des mets proposés, présences prévues, contingents présents, popularité observée (ADR 0170),
 * stock théorique, production observée sur {@value #FENETRE_PERTES_JOURS} jours —, valide les variations qui en dépendent, puis confie le calcul au domaine.
 * Rien n'est écrit.
 */
public record Simulateur(SourcesSimulation sources, SimulateurScenario calcul, Horloge horloge) {

    /** Mets lus au plus (ceux de la période et les mets proposés) : la borne du port publié du coût. */
    public static final int METS_MAX = CoutsPublies.RECETTES_MAX;
    /** Fenêtre de la production observée, avant la période. */
    public static final int FENETRE_PERTES_JOURS = 56;
    /** Portions produites au moins pour qu'un mets ait son propre taux de pertes ; sinon celui du site. */
    public static final int OBSERVATIONS_MINIMUM = 20;
    public static final String METS_INCONNU = "menu.simulation.mets-inconnu";
    public static final String PRIX_SANS_COUT = "menu.simulation.prix-sans-cout";
    /** Stratégie de répartition publiée (ADR 0170) : popularité observée, parts égales au repli. */
    public static final String REPARTITION = "popularite-observee";
    private static final int DECIMALES_TAUX = 4;

    public Simulateur {
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(calcul, "calcul");
        Objects.requireNonNull(horloge, "horloge");
    }

    /** Le cycle lu (détail et menus), la période et les variations validées. */
    public record Demande(CycleDetailVue cycle, MenusDuCycleVue menus, Horizon periode, Variations variations) {

        public Demande {
            Objects.requireNonNull(cycle, "cycle");
            Objects.requireNonNull(menus, "menus");
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(variations, "variations");
        }

        DonneesSimulation.Cycle cycleSimule() {
            return new DonneesSimulation.Cycle(menus.menus(), menus.debut(), periode);
        }
    }

    /** Ce que la simulation a lu des autres modules. */
    record Lecture(Map<RecetteId, MetsChiffreVue> mets, PresencesPrevuesVue presences, TauxPertesLus pertes, boolean montantsVisibles) {
    }

    /** Taux de pertes et nombre de mets assez observés. */
    record TauxPertesLus(TauxPertes taux, int metsObserves) {
    }

    /**
     * @throws SimulationTropVaste au-delà de {@value #METS_MAX} mets
     * @throws ValidationEchouee   un mets proposé inconnu du bottin, ou un prix qui varie sans la permission de lire les coûts du site
     */
    public SimulationVue simuler(LocataireId locataire, Demande demande, Optional<ScenarioResumeVue> scenario) {
        Lecture lue = lire(locataire, demande);
        PresencesLues presences = presences(locataire, demande, lue.presences());
        RepartitionObservee repartition = new LectureRepartition(sources.previsions().popularites(), sources.previsions().mets())
                .lire(locataire, demande.menus().site(),
                        new LectureRepartition.Scenario(demande.cycleSimule(), demande.variations(), lue.mets().keySet()));
        DonneesSimulation donnees = new DonneesSimulation(demande.cycleSimule(), presences.prevues(), ingredients(lue.mets()),
                stocks(locataire, demande, lue.mets()), lue.pertes().taux(), repartition);
        ResultatSimulation resultat = calcul.simuler(donnees, demande.variations());
        return PublicationSimulation.vue(new PublicationSimulation.Publiee(demande, lue, resultat, facteurs(demande, lue, donnees),
                presences.contingents()), horloge.maintenant(), scenario);
    }

    /** Présences prévues et contingents présents sur la période, par nom. */
    record PresencesLues(PresencesPrevues prevues, List<SimulationVue.ContingentSimule> contingents) {
    }

    private Lecture lire(LocataireId locataire, Demande demande) {
        String site = demande.menus().site().valeur().toString();
        boolean visibles = sources.portee().detient(CoutsPublies.PERMISSION_LECTURE)
                && sources.portee().autorise(CoutsPublies.PERMISSION_LECTURE, site);
        exigerCouts(demande.variations(), visibles);
        Set<RecetteId> demandes = new HashSet<>();
        demande.cycleSimule().repas().forEach(repas -> demandes.addAll(demande.menus().menus().choix(repas.repas())));
        demande.variations().remplacements().forEach(remplacement -> demandes.add(remplacement.propose()));
        if (demandes.size() > METS_MAX) {
            throw new SimulationTropVaste();
        }
        Map<RecetteId, MetsChiffreVue> mets = demandes.isEmpty() ? Map.of()
                : sources.chiffrages().chiffrages(locataire, demande.menus().site(), demande.periode().du(), demandes);
        exigerConnus(demande.variations(), mets.keySet());
        return new Lecture(mets, sources.previsions().presences().prevues(locataire, demande.menus().site(), demande.periode()),
                pertes(locataire, demande), visibles);
    }

    private static void exigerCouts(Variations variations, boolean visibles) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < variations.liste().size(); rang++) {
            if (variations.liste().get(rang) instanceof VariationPrix && !visibles) {
                erreurs.add(new ErreurChamp("variations[" + rang + "].nature", PRIX_SANS_COUT));
            }
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    private static void exigerConnus(Variations variations, Set<RecetteId> connus) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < variations.liste().size(); rang++) {
            Variation variation = variations.liste().get(rang);
            if (variation instanceof RemplacementMets remplacement && !connus.contains(remplacement.propose())) {
                erreurs.add(new ErreurChamp("variations[" + rang + "].proposeId", METS_INCONNU));
            }
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    private PresencesLues presences(LocataireId locataire, Demande demande, PresencesPrevuesVue prevues) {
        Map<LocalDate, Map<UUID, Integer>> contingents = new HashMap<>();
        Map<UUID, String> noms = new HashMap<>();
        sources.previsions().rotations().presences(locataire, demande.menus().site(), demande.periode().du(), demande.periode().au())
                .forEach(jour -> {
                    contingents.put(jour.jour(), jour.contingents().stream()
                            .collect(Collectors.toMap(PresenceContingentVue::id, PresenceContingentVue::effectif, Integer::sum)));
                    jour.contingents().forEach(contingent -> noms.putIfAbsent(contingent.id(), contingent.nom()));
                });
        return new PresencesLues(new PresencesPrevues(prevues.repas(), contingents), noms.entrySet().stream()
                .map(nom -> new SimulationVue.ContingentSimule(nom.getKey(), nom.getValue()))
                .sorted(Comparator.comparing(SimulationVue.ContingentSimule::nom)
                        .thenComparing(contingent -> contingent.id().toString())).toList());
    }

    private static Map<RecetteId, List<IngredientParPortion>> ingredients(Map<RecetteId, MetsChiffreVue> mets) {
        Map<RecetteId, List<IngredientParPortion>> ingredients = new HashMap<>();
        mets.forEach((recette, vue) -> ingredients.put(recette, vue.ingredients().stream().map(ingredient ->
                new IngredientParPortion(ingredient.denreeId(), ingredient.quantiteParPortion(), ingredient.coutUnitaire())).toList()));
        return ingredients;
    }

    private Map<UUID, BigDecimal> stocks(LocataireId locataire, Demande demande, Map<RecetteId, MetsChiffreVue> mets) {
        Set<UUID> denrees = mets.values().stream().flatMap(vue -> vue.ingredients().stream()).map(MetsChiffreVue.Ingredient::denreeId)
                .collect(Collectors.toSet());
        return denrees.isEmpty() ? Map.of() : sources.production().stocks().stocks(locataire,
                demande.menus().site().valeur().toString(), denrees);
    }

    private TauxPertesLus pertes(LocataireId locataire, Demande demande) {
        Map<RecetteId, ProductionObserveeVue> observees = sources.production().pertes().observees(locataire, demande.menus().site(),
                demande.periode().du().minusDays(FENETRE_PERTES_JOURS), demande.periode().du().minusDays(1));
        Map<RecetteId, BigDecimal> parMets = new HashMap<>();
        BigDecimal produites = BigDecimal.ZERO;
        BigDecimal perdues = BigDecimal.ZERO;
        for (Map.Entry<RecetteId, ProductionObserveeVue> observee : observees.entrySet()) {
            produites = produites.add(observee.getValue().produites());
            perdues = perdues.add(observee.getValue().perdues());
            if (observee.getValue().produites().compareTo(BigDecimal.valueOf(OBSERVATIONS_MINIMUM)) >= 0) {
                parMets.put(observee.getKey(), taux(observee.getValue().perdues(), observee.getValue().produites()));
            }
        }
        BigDecimal site = produites.signum() == 0 ? BigDecimal.ZERO : taux(perdues, produites);
        return new TauxPertesLus(new TauxPertes(parMets, site), parMets.size());
    }

    private static BigDecimal taux(BigDecimal perdues, BigDecimal produites) {
        return perdues.divide(produites, MathContext.DECIMAL128).setScale(DECIMALES_TAUX, RoundingMode.HALF_UP);
    }

    private static List<Facteur> facteurs(Demande demande, Lecture lue, DonneesSimulation donnees) {
        List<RepasDate> repas = donnees.cycle().repas();
        long sansPrevision = repas.stream().filter(simule -> donnees.presences().du(simule).isEmpty()).count();
        LectureRepartition.Comptes repartis = LectureRepartition.compter(donnees.repartition(), donnees.cycle(), demande.variations());
        return List.of(new Facteur("horizonJours", Integer.toString(demande.periode().jours())),
                new Facteur("repasSimules", Integer.toString(repas.size())),
                new Facteur("repasSansPrevision", Long.toString(sansPrevision)),
                new Facteur("strategiePrevision", lue.presences().strategie()),
                new Facteur("repartition", REPARTITION),
                new Facteur("repasParPopularite", Integer.toString(repartis.parPopularite())),
                new Facteur("repasPartsEgales", Integer.toString(repartis.partsEgales())),
                new Facteur("datePrix", demande.periode().du().toString()),
                new Facteur("fenetrePertesJours", Integer.toString(FENETRE_PERTES_JOURS)),
                new Facteur("tauxPertesSite", lue.pertes().taux().site().toPlainString()),
                new Facteur("metsObservesPertes", Integer.toString(lue.pertes().metsObserves())),
                new Facteur("metsInconnus", Long.toString(donnees.cycle().repas().stream()
                        .flatMap(simule -> demande.menus().menus().choix(simule.repas()).stream()).distinct()
                        .filter(mets -> !donnees.connait(mets)).count())));
    }
}
