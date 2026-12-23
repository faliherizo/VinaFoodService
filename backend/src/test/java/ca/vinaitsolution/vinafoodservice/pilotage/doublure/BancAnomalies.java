package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerParametresAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.TraiterAnomalieGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PortionsServiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PresencesReellesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.AnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireParametresAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AuteursAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.CalculAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FiltrageAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurCorrectionsRepetees;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurModificationsTardives;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPortionsHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurPresencesHorsNorme;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.DetecteurSaisiesIncoherentes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.HorodatageTraitement;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.LecturesAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ObjetsSaisis;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.TempsDetection;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Banc des anomalies de saisie (VF-31) : deux sites, horloge au 5 décembre 2026 à 15 h (UTC), saisies tracées, présences et portions
 * servies fixées par site et filtrées comme les ports publiés, paramètres et traitements en mémoire, rôles des auteurs, permissions
 * réglables (absente : non détenue ; vide : tout le tenant).
 */
public final class BancAnomalies {

    public static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 5);
    public static final String PRESENCE = "prevision.presence-reelle";
    public static final String PRODUCTION = "production.repas";
    public static final Acteur CHEF = new Acteur("chef");
    public static final Acteur COMMIS = new Acteur("commis");

    public final LocataireId locataire = new LocataireId(UUID.randomUUID());
    public final UUID camp = UUID.randomUUID();
    public final UUID cafeteria = UUID.randomUUID();
    public final UUID diner = UUID.randomUUID();
    public final UUID souper = UUID.randomUUID();
    public final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-05T15:00:00Z"));
    public final Map<UUID, List<SaisiePilotageVue>> saisies = new HashMap<>();
    public final Map<UUID, List<ValeurRepasPilotageVue>> presences = new HashMap<>();
    public final Map<UUID, List<ValeurRepasPilotageVue>> portions = new HashMap<>();
    public final Map<Acteur, List<String>> roles = new HashMap<>();
    public final ParametresAnomaliesRepositoryMemoire parametres = new ParametresAnomaliesRepositoryMemoire();
    public final TraitementsAnomaliesMemoire traitements = new TraitementsAnomaliesMemoire();
    public final Map<String, Optional<Set<UUID>>> permissions = new HashMap<>();
    public final List<Set<Acteur>> lecturesRoles = new ArrayList<>();
    public final LectureUniqueDirecte lecture = new LectureUniqueDirecte();
    public boolean presencesEnPanne;
    public int lecturesSaisies;
    public int lecturesLibelles;

    /** Toutes les lectures des détecteurs et la gestion des anomalies, sur le tenant entier. */
    public BancAnomalies toutLeTenant() {
        List.of("pilotage.anomalies.lire", "pilotage.anomalies.traiter", "pilotage.anomalies.configurer", DetecteurAnomalies.LECTURE_PREVISION,
                DetecteurAnomalies.LECTURE_PRODUCTION).forEach(permission -> permissions.put(permission, Optional.empty()));
        return this;
    }

    public void limiter(String permission, UUID... sites) {
        permissions.put(permission, Optional.of(Set.of(sites)));
    }

    public PorteeUtilisateur portee() {
        return permission -> permissions.getOrDefault(permission, Optional.of(Set.of()));
    }

    public List<SitePilotageVue> sites() {
        return List.of(new SitePilotageVue(camp, "Camp Lac-Vert"), new SitePilotageVue(cafeteria, "Cafétéria Centre-Nord"));
    }

    public SitePilotageVue siteCamp() {
        return sites().getFirst();
    }

    /** Saisies des sites sur la fenêtre, par site, de la plus ancienne à la plus récente, comme le port publié. */
    public SaisiesPilotage lecteurSaisies() {
        return (locataire, criteres) -> {
            lecturesSaisies++;
            Map<UUID, List<SaisiePilotageVue>> lues = new HashMap<>();
            BancAlertes.parSite(saisies, criteres.sites(), saisie -> !saisie.le().isBefore(criteres.depuis())
                    && saisie.le().isBefore(criteres.jusqua())).forEach((site, duSite) -> lues.put(site, duSite.stream()
                    .sorted(Comparator.comparing(SaisiePilotageVue::le)).toList()));
            return lues;
        };
    }

    public PresencesReellesPilotage lecteurPresences() {
        return (locataire, criteres) -> {
            if (presencesEnPanne) {
                throw new IllegalStateException("prevision indisponible");
            }
            return dans(presences, criteres);
        };
    }

    public PortionsServiesPilotage lecteurPortions() {
        return (locataire, criteres) -> dans(portions, criteres);
    }

    private static Map<UUID, List<ValeurRepasPilotageVue>> dans(Map<UUID, List<ValeurRepasPilotageVue>> parSite,
                                                                CriteresJoursSites criteres) {
        return BancAlertes.parSite(parSite, criteres.sites(), valeur -> !valeur.jour().isBefore(criteres.du())
                && !valeur.jour().isAfter(criteres.au()));
    }

    public RolesActeurs lecteurRoles() {
        return (locataire, acteurs) -> {
            lecturesRoles.add(Set.copyOf(acteurs));
            Map<Acteur, List<String>> lus = new HashMap<>(roles);
            lus.keySet().retainAll(acteurs);
            return lus;
        };
    }

    public ObjetsSaisis objets() {
        return new ObjetsSaisis((locataire, langue) -> {
            lecturesLibelles++;
            return Map.of(diner, "Dîner", souper, "Souper");
        });
    }

    public AuteursAnomalies auteurs() {
        return new AuteursAnomalies(lecteurRoles());
    }

    public List<DetecteurAnomalies> detecteurs() {
        return List.of(new DetecteurCorrectionsRepetees(lecteurSaisies(), auteurs()), new DetecteurPresencesHorsNorme(lecteurPresences()),
                new DetecteurPortionsHorsNorme(lecteurPortions()),
                new DetecteurSaisiesIncoherentes(new DetecteurSaisiesIncoherentes.Sources(lecteurPresences(), lecteurPortions())),
                new DetecteurModificationsTardives(lecteurSaisies(), auteurs()));
    }

    public CalculAnomalies calcul() {
        return new CalculAnomalies(new LecturesAnomalies(locataire -> sites(), parametres, traitements, objets()), portee(), detecteurs(),
                new TempsDetection(horloge, ZoneOffset.UTC));
    }

    public FiltrageAnomalies filtrage() {
        return new FiltrageAnomalies(calcul(), lecture);
    }

    public AnomaliesGestionnaire anomalies() {
        return new AnomaliesGestionnaire(filtrage(), horloge);
    }

    public TraiterAnomalieGestionnaire traiter() {
        return new TraiterAnomalieGestionnaire(calcul(), traitements, portee(), new HorodatageTraitement(UUID::randomUUID, horloge));
    }

    public RemplacerParametresAnomaliesGestionnaire remplacer() {
        return new RemplacerParametresAnomaliesGestionnaire(parametres, portee(), horloge);
    }

    public LireParametresAnomaliesGestionnaire lire() {
        return new LireParametresAnomaliesGestionnaire(parametres);
    }

    /** Clé d'une saisie de repas tracée : « site|jour|repas ». */
    public String objet(UUID site, LocalDate jour, UUID repas) {
        return ObjetsSaisis.cleRepas(site, jour, repas);
    }

    /** Saisie tracée d'un repas du site, à l'instant donné. */
    public void saisir(UUID site, Saisie saisie) {
        saisies.computeIfAbsent(site, cle -> new ArrayList<>()).add(new SaisiePilotageVue(saisie.nature(),
                objet(site, saisie.jour(), saisie.repas()), Optional.of(saisie.jour()), saisie.valeur().map(BigDecimal::valueOf),
                saisie.auteur(), saisie.le()));
    }

    /** Saisie d'un repas : nature, jour, repas, valeur facultative, auteur, instant. */
    public record Saisie(String nature, LocalDate jour, UUID repas, Optional<Integer> valeur, Acteur auteur, Instant le) {
    }

    /** Présence (ou portions) d'un repas, un jour donné. */
    public void ajouter(Map<UUID, List<ValeurRepasPilotageVue>> parSite, UUID site, ValeurRepasPilotageVue valeur) {
        parSite.computeIfAbsent(site, cle -> new ArrayList<>()).add(valeur);
    }

    /** Historique régulier d'un repas sur {@code jours} jours avant aujourd'hui (exclus) : 140, 143, 146, 149, 152, puis de nouveau. */
    public void historique(Map<UUID, List<ValeurRepasPilotageVue>> parSite, UUID site, UUID repas, int jours) {
        for (int ecart = 1; ecart <= jours; ecart++) {
            ajouter(parSite, site, new ValeurRepasPilotageVue(AUJOURDHUI.minusDays(ecart), repas, BigDecimal.valueOf(140 + (ecart % 5) * 3L)));
        }
    }
}
