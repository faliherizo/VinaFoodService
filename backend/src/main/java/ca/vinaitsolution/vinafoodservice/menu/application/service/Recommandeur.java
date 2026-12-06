package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RecommandationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.AdmissionRegles;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreRecommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsConnu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SurplusAReemployer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Recommandations d'une stratégie pour un cycle (VF-19, ADR 0143) : lit seulement ce que la stratégie exige — surplus du site,
 * portions servies d'un an et d'une saison, candidats du bottin par type de plat —, borne chaque lecture (refus explicite au-delà),
 * applique la stratégie avec l'admission par les règles actives, écarte les propositions déjà décidées et ajoute le coût par portion
 * des mets en cause quand la personne peut le lire.
 */
public record Recommandeur(RegistreRecommandations registre, SourcesRecommandation sources, DecisionsRecommandationLecture decisions) {

    /** Candidats lus du bottin par type de plat, au plus. */
    public static final int CANDIDATS_PAR_TYPE = 20;
    /** Mets connus d'une recommandation (cycle, candidats, surplus, historique), au plus. */
    public static final int METS_MAX = 500;
    /** Types de plat dont on lit des candidats, au plus. */
    public static final int TYPES_MAX = 25;
    /** Historique lu : un an et une saison avant l'horizon. */
    public static final int HISTORIQUE_JOURS = 365 + 28;

    public Recommandeur {
        Objects.requireNonNull(registre, "registre");
        Objects.requireNonNull(sources, "sources");
        Objects.requireNonNull(decisions, "decisions");
    }

    /** Stratégie et horizon demandés. */
    public record Demande(CodeRecommandation code, Horizon horizon) {

        public Demande {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(horizon, "horizon");
        }
    }

    /** Recommandations, noms des mets en cause et facteurs d'ensemble. */
    public record Resultat(Recommandations recommandations, Map<RecetteId, String> noms, List<Facteur> facteurs) {
    }

    /** Mets connus de la lecture, du cycle et des sources. */
    private record Lecture(List<SurplusMenuVue> surplus, List<ServiceObserve> historique, Map<RecetteId, MetsComposeVue> composes) {
    }

    public Resultat recommander(LocataireId locataire, CycleId id, MenusDuCycleVue cycle, Demande demande) {
        PolitiqueRecommandation politique = registre.exiger(demande.code());
        Lecture lue = lire(locataire, cycle, demande.horizon(), politique);
        Map<RecetteId, MetsComposeVue> composes = new HashMap<>(lue.composes());
        Map<TypePlatId, List<RecetteId>> candidats = politique.exigeCandidatsDuBottin()
                ? candidatsDuBottin(locataire, cycle, demande.horizon(), composes) : observes(lue.historique(), composes);
        borner(composes.size());
        Set<RecetteId> autres = new HashSet<>(composes.keySet());
        autres.removeAll(cycle.menus().mets());
        AdmissionRegles admission = sources.controles().admission(locataire, cycle, demande.horizon().du(), autres);
        Recommandations recommandations = politique.recommander(new ContexteRecommandation(cycle.menus(), cycle.debut(), demande.horizon(),
                connus(composes), candidats, lue.surplus().stream().map(Recommandeur::surplus).toList(), lue.historique(), admission))
                .sauf(decisions.cles(locataire, id));
        return new Resultat(chiffrer(locataire, cycle, demande.horizon(), recommandations), noms(composes, lue.surplus()),
                List.of(new Facteur("horizonJours", Integer.toString(demande.horizon().jours())),
                        new Facteur("reglesBloquantes", Long.toString(admission.reglesBloquantes())),
                        new Facteur("candidatsParType", Integer.toString(CANDIDATS_PAR_TYPE))));
    }

    private Lecture lire(LocataireId locataire, MenusDuCycleVue cycle, Horizon horizon, PolitiqueRecommandation politique) {
        List<SurplusMenuVue> surplus = politique.exigeSurplus() ? sources.production().surplus().utilisables(locataire, cycle.site(), horizon.du())
                : List.of();
        List<ServiceObserve> historique = politique.exigeHistorique() ? sources.production().portions().servies(locataire, cycle.site(),
                horizon.du().minusDays(HISTORIQUE_JOURS), horizon.du().minusDays(1)) : List.of();
        Set<RecetteId> demandes = new HashSet<>(cycle.menus().mets());
        surplus.forEach(vue -> demandes.add(new RecetteId(vue.recetteId())));
        historique.forEach(observe -> demandes.add(observe.recette()));
        borner(demandes.size());
        return new Lecture(surplus, historique, demandes.isEmpty() ? Map.of() : sources.compositions().composes(locataire, demandes));
    }

    /** Candidats du bottin, par type des mets servis dans l'horizon (au plus {@value #TYPES_MAX} types). */
    private Map<TypePlatId, List<RecetteId>> candidatsDuBottin(LocataireId locataire, MenusDuCycleVue cycle, Horizon horizon,
                                                              Map<RecetteId, MetsComposeVue> composes) {
        Set<TypePlatId> types = horizon.repas(cycle.menus(), cycle.debut()).stream()
                .flatMap(repas -> cycle.menus().choix(repas.repas()).stream()).map(composes::get).filter(Objects::nonNull)
                .map(MetsComposeVue::typePlatId).filter(Objects::nonNull).map(TypePlatId::new)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (types.size() > TYPES_MAX) {
            throw new RecommandationTropVaste();
        }
        Map<TypePlatId, List<RecetteId>> candidats = new HashMap<>();
        types.forEach(type -> {
            List<MetsComposeVue> lus = sources.compositions().candidats(locataire, type, CANDIDATS_PAR_TYPE);
            lus.forEach(vue -> composes.putIfAbsent(new RecetteId(vue.id()), vue));
            candidats.put(type, lus.stream().map(vue -> new RecetteId(vue.id())).toList());
        });
        return candidats;
    }

    /** Mets observés à l'historique, par type de plat : les candidats des mets appréciés. */
    private static Map<TypePlatId, List<RecetteId>> observes(List<ServiceObserve> historique, Map<RecetteId, MetsComposeVue> composes) {
        Map<TypePlatId, Set<RecetteId>> parType = new HashMap<>();
        historique.stream().map(ServiceObserve::recette).distinct().forEach(recette -> Optional.ofNullable(composes.get(recette))
                .map(MetsComposeVue::typePlatId).ifPresent(type -> parType.computeIfAbsent(new TypePlatId(type), cle -> new HashSet<>())
                        .add(recette)));
        return parType.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entree -> entree.getValue().stream()
                .sorted(Comparator.comparing(recette -> recette.valeur().toString())).toList()));
    }

    private static void borner(int mets) {
        if (mets > METS_MAX) {
            throw new RecommandationTropVaste();
        }
    }

    private static Map<RecetteId, MetsConnu> connus(Map<RecetteId, MetsComposeVue> composes) {
        return composes.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entree -> new MetsConnu(entree.getKey(),
                Optional.ofNullable(entree.getValue().typePlatId()).map(TypePlatId::new), entree.getValue().denrees())));
    }

    private static SurplusAReemployer surplus(SurplusMenuVue vue) {
        return new SurplusAReemployer(vue.id(), new RecetteId(vue.recetteId()), vue.portions(), vue.jour(), vue.utiliserAuPlusTard());
    }

    private static Map<RecetteId, String> noms(Map<RecetteId, MetsComposeVue> composes, List<SurplusMenuVue> surplus) {
        Map<RecetteId, String> noms = new TreeMap<>(Comparator.comparing(recette -> recette.valeur().toString()));
        surplus.forEach(vue -> noms.put(new RecetteId(vue.recetteId()), vue.nomMets()));
        composes.forEach((recette, vue) -> noms.put(recette, vue.nom()));
        return noms;
    }

    /** Coût par portion du mets remplacé et du mets proposé (ADR 0121), si la personne peut lire les coûts du site. */
    private Recommandations chiffrer(LocataireId locataire, MenusDuCycleVue cycle, Horizon horizon, Recommandations recommandations) {
        String site = cycle.site().valeur().toString();
        if (recommandations.propositions().isEmpty() || !sources.chiffrage().portee().detient(CoutsPublies.PERMISSION_LECTURE)
                || !sources.chiffrage().portee().autorise(CoutsPublies.PERMISSION_LECTURE, site)) {
            return recommandations;
        }
        Set<RecetteId> enCause = new HashSet<>();
        recommandations.propositions().forEach(proposition -> {
            proposition.remplace().ifPresent(enCause::add);
            enCause.add(proposition.propose());
        });
        Map<RecetteId, CoutMetsVue> couts = sources.chiffrage().couts().couts(locataire, cycle.site(), horizon.du(), enCause);
        return new Recommandations(recommandations.propositions().stream().map(proposition -> proposition.avec(facteursCout(proposition,
                couts))).toList(), recommandations.introuvables(), recommandations.facteurs());
    }

    private static List<Facteur> facteursCout(Proposition proposition, Map<RecetteId, CoutMetsVue> couts) {
        List<Facteur> facteurs = new ArrayList<>();
        proposition.remplace().map(couts::get).ifPresent(cout -> facteurs.add(new Facteur("coutRemplace",
                cout.coutParPortion().toPlainString())));
        Optional.ofNullable(couts.get(proposition.propose())).ifPresent(cout -> facteurs.add(new Facteur("coutPropose",
                cout.coutParPortion().toPlainString())));
        return facteurs;
    }
}
