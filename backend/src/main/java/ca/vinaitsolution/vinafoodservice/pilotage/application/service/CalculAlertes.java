package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SiteAbonnableVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Calcul des alertes à la lecture (EF-47, ADR 0149) : chaque source d'un type activé par le tenant examine ensemble, en une lecture
 * (VF-34b, ADR 0163), les sites où l'utilisateur détient toutes ses permissions de lecture (ADR 0101) ; une source en échec est
 * annoncée par son code sans éteindre les autres. L'état de chaque alerte vient de son dernier accusé.
 */
public class CalculAlertes {

    private static final Comparator<AlerteVue> ORDRE = Comparator.<AlerteVue, Integer>comparing(vue -> vue.alerte().gravite().ordinal())
            .thenComparing(vue -> vue.alerte().echeance().orElse(LocalDate.MAX))
            .thenComparing(vue -> vue.alerte().type().ordinal())
            .thenComparing(AlerteVue::nomSite)
            .thenComparing(vue -> vue.alerte().objet().nom())
            .thenComparing(vue -> vue.alerte().cle());

    private final LecturesAlertes lectures;
    private final PorteeUtilisateur portee;
    private final List<SourceAlertes> sources;
    private final Horloge horloge;

    public CalculAlertes(LecturesAlertes lectures, PorteeUtilisateur portee, List<SourceAlertes> sources, Horloge horloge) {
        this.lectures = Objects.requireNonNull(lectures, "lectures");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.sources = List.copyOf(sources);
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * Alertes des sites lisibles, ou du seul site demandé.
     *
     * @throws SitePilotageIntrouvable si le site demandé n'a aucune alerte lisible par l'utilisateur, est inconnu ou d'un autre tenant
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une lecture par source, par site ≤ 100 échéances ou ≤ 6 000 positions ; ≤ 20 000 alertes")
    public ResultatAlertes alertes(LocataireId locataire, Optional<UUID> site) {
        List<SitePilotageVue> lisibles = lisibles(locataire);
        if (site.isPresent() && lisibles.stream().noneMatch(lisible -> lisible.id().equals(site.get()))) {
            throw new SitePilotageIntrouvable();
        }
        return calculer(locataire, lisibles, retenu -> site.map(retenu::equals).orElse(true));
    }

    /** Alertes de ces seuls sites (indicateur du tableau de bord), chacune sous les permissions de sa source. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une lecture par source, par site ≤ 100 échéances ou ≤ 6 000 positions ; ≤ 20 000 alertes")
    public ResultatAlertes alertesDesSites(LocataireId locataire, Set<UUID> sites) {
        return calculer(locataire, lisibles(locataire), sites::contains);
    }

    /**
     * Types d'alerte que l'utilisateur peut suivre, site par site (VF-50) : un type l'est là où il lit l'une de ses sources ; seuls
     * les sites où il en lit au moins un figurent, sans rien calculer.
     */
    public List<SiteAbonnableVue> lisibilite(LocataireId locataire) {
        return lisibles(locataire).stream().map(site -> new SiteAbonnableVue(site.id(), site.nom(), sources.stream()
                .filter(source -> autorise(source, site)).map(SourceAlertes::type).distinct().sorted().toList())).toList();
    }

    private List<SitePilotageVue> lisibles(LocataireId locataire) {
        return lectures.sites().sites(locataire).stream()
                .filter(site -> sources.stream().anyMatch(source -> autorise(source, site))).toList();
    }

    private ResultatAlertes calculer(LocataireId locataire, List<SitePilotageVue> lisibles, Predicate<UUID> retenu) {
        ParametresAlertes parametres = lectures.parametres().charger(locataire).orElseGet(() -> ParametresAlertes.parDefaut(locataire));
        Map<UUID, String> unites = lectures.unites().codes(locataire);
        LocalDate aujourdhui = horloge.aujourdhui();
        List<AlerteVue> sansEtat = new ArrayList<>();
        Set<String> indisponibles = new TreeSet<>();
        for (SourceAlertes source : sources) {
            if (!parametres.reglage(source.type()).estActif()) {
                continue;
            }
            List<SitePilotageVue> examines = lisibles.stream().filter(site -> retenu.test(site.id()) && autorise(source, site)).toList();
            if (examines.isEmpty()) {
                continue;
            }
            Map<UUID, String> noms = examines.stream().collect(Collectors.toMap(SitePilotageVue::id, SitePilotageVue::nom));
            try {
                source.alertes(new ContexteAlertes(locataire, examines, aujourdhui, parametres, unites))
                        .forEach(alerte -> sansEtat.add(new AlerteVue(alerte, noms.get(alerte.siteId()), EtatAlerte.NOUVELLE)));
            } catch (RuntimeException echec) {
                indisponibles.add(source.code());
            }
        }
        return new ResultatAlertes(avecEtats(locataire, sansEtat), lisibles, indisponibles);
    }

    private List<AlerteVue> avecEtats(LocataireId locataire, List<AlerteVue> alertes) {
        Map<String, EtatAlerte> etats = lectures.accuses().etats(locataire, alertes.stream().map(vue -> vue.alerte().cle())
                .collect(Collectors.toSet()));
        return alertes.stream().map(vue -> new AlerteVue(vue.alerte(), vue.nomSite(),
                etats.getOrDefault(vue.alerte().cle(), EtatAlerte.NOUVELLE))).sorted(ORDRE).toList();
    }

    private boolean autorise(SourceAlertes source, SitePilotageVue site) {
        return source.permissions().stream().allMatch(permission -> portee.autorise(permission, site.id().toString()));
    }
}
