package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;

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
import java.util.stream.Collectors;

/**
 * Détection des anomalies à la lecture (EF-63, ADR 0155) : chaque détecteur d'un type activé par le tenant examine, un à un, les
 * sites où l'utilisateur lit les anomalies et détient toutes les permissions du détecteur (ADR 0101) ; un détecteur en échec est
 * annoncé par son code sans éteindre les autres. L'état de chaque anomalie vient de son dernier traitement.
 */
public class CalculAnomalies {

    private static final Comparator<AnomalieVue> ORDRE = Comparator.<AnomalieVue, Integer>comparing(vue -> vue.anomalie().gravite()
                    .ordinal())
            .thenComparing(vue -> vue.anomalie().jour(), Comparator.reverseOrder())
            .thenComparing(vue -> vue.anomalie().type().ordinal())
            .thenComparing(AnomalieVue::nomSite)
            .thenComparing(vue -> vue.anomalie().cle());

    private final LecturesAnomalies lectures;
    private final PorteeUtilisateur portee;
    private final List<DetecteurAnomalies> detecteurs;
    private final TempsDetection temps;

    public CalculAnomalies(LecturesAnomalies lectures, PorteeUtilisateur portee, List<DetecteurAnomalies> detecteurs, TempsDetection temps) {
        this.lectures = Objects.requireNonNull(lectures, "lectures");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.detecteurs = List.copyOf(detecteurs);
        this.temps = Objects.requireNonNull(temps, "temps");
    }

    /**
     * Anomalies des sites lisibles, ou du seul site demandé, des jours examinés à partir de {@code depuis}.
     *
     * @throws SitePilotageIntrouvable si le site demandé n'a aucune anomalie lisible par l'utilisateur, est inconnu ou d'un autre tenant
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site et par détecteur, ≤ 5 000 saisies ou ≤ 121 jours de présences et de portions")
    public ResultatAnomalies anomalies(LocataireId locataire, Optional<UUID> site, LocalDate depuis) {
        List<SitePilotageVue> lisibles = lectures.sites().sites(locataire).stream()
                .filter(lisible -> detecteurs.stream().anyMatch(detecteur -> autorise(detecteur, lisible))).toList();
        if (site.isPresent() && lisibles.stream().noneMatch(lisible -> lisible.id().equals(site.get()))) {
            throw new SitePilotageIntrouvable();
        }
        List<SitePilotageVue> examines = lisibles.stream().filter(lisible -> site.map(lisible.id()::equals).orElse(true)).toList();
        Detection detection = detecter(locataire, examines, temps.depuis(depuis));
        return new ResultatAnomalies(detection.anomalies(), lisibles, detection.indisponibles());
    }

    /** Anomalies d'un seul site (alerte VF-14 « Anomalie »), chacune sous les permissions de son détecteur ; détecteurs en échec tus. */
    @LectureComposeeBornee(borne = "un site ; par détecteur, ≤ 5 000 saisies ou ≤ 121 jours de présences et de portions")
    public List<AnomalieVue> anomaliesDuSite(LocataireId locataire, SitePilotageVue site, LocalDate depuis) {
        return detecter(locataire, List.of(site), temps.depuis(depuis)).anomalies();
    }

    /** Anomalies détectées et codes des détecteurs en échec. */
    private record Detection(List<AnomalieVue> anomalies, Set<String> indisponibles) {
    }

    private Detection detecter(LocataireId locataire, List<SitePilotageVue> sites, FenetreDetection fenetre) {
        ParametresAnomalies parametres = lectures.parametres().charger(locataire).orElseGet(() -> ParametresAnomalies.parDefaut(locataire));
        List<AnomalieVue> sansEtat = new ArrayList<>();
        Set<String> indisponibles = new TreeSet<>();
        for (DetecteurAnomalies detecteur : detecteurs) {
            if (!parametres.reglage(detecteur.type()).estActif()) {
                continue;
            }
            sites.stream().filter(site -> autorise(detecteur, site)).forEach(site -> {
                try {
                    detecteur.detecter(new ContexteDetection(locataire, site, fenetre, parametres.reglage(detecteur.type())))
                            .forEach(anomalie -> sansEtat.add(new AnomalieVue(anomalie, site.nom(), EtatAnomalie.A_EXAMINER)));
                } catch (RuntimeException echec) {
                    indisponibles.add(detecteur.code());
                }
            });
        }
        return new Detection(avecEtats(locataire, sansEtat), indisponibles);
    }

    private List<AnomalieVue> avecEtats(LocataireId locataire, List<AnomalieVue> anomalies) {
        Map<String, EtatAnomalie> etats = lectures.traitements().etats(locataire, anomalies.stream().map(vue -> vue.anomalie().cle())
                .collect(Collectors.toSet()));
        return anomalies.stream().map(vue -> new AnomalieVue(vue.anomalie(), vue.nomSite(),
                etats.getOrDefault(vue.anomalie().cle(), EtatAnomalie.A_EXAMINER))).sorted(ORDRE).toList();
    }

    private boolean autorise(DetecteurAnomalies detecteur, SitePilotageVue site) {
        String installation = site.id().toString();
        return portee.autorise(PermissionPilotage.LIRE_ANOMALIES.code(), installation)
                && detecteur.permissions().stream().allMatch(permission -> portee.autorise(permission, installation));
    }
}
