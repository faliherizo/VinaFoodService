package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PresencesConvivesPubliees;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresencesConvivesPublieesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.ConvivesSite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : une requête des présences réelles sommées par site et par jour, une des cédules des sites avec l'effectif
 * de leur contingent, puis le décompte du domaine ({@link ConvivesSite}) site par site, en mémoire. Les repas offerts chaque jour sont
 * les types de repas en vigueur du catalogue désigné. Requêtes au texte fixe et paramétrées ; la RLS isole le tenant, les requêtes
 * le filtrent aussi.
 */
@Component
public class PresencesConvivesPublieesAdaptateur implements PresencesConvivesPubliees {

    static final String REELLES = "SELECT site_id, jour, SUM(nombre) AS nombre FROM prevision.presence_reelle "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND jour BETWEEN :du AND :au GROUP BY site_id, jour";
    static final String CEDULES = "SELECT c.id, c.contingent_id, c.site_id, c.jours_presents, c.jours_absents, c.premiere_arrivee, "
            + "k.effectif FROM prevision.cedule c JOIN prevision.contingent k ON k.locataire_id = c.locataire_id "
            + "AND k.id = c.contingent_id WHERE c.locataire_id = :locataire AND c.site_id IN (:sites) AND c.premiere_arrivee <= :au";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TypesPrevision types;

    public PresencesConvivesPublieesAdaptateur(JdbcClient jdbc, PorteeLocataire portee, TypesPrevision types) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.types = types;
    }

    /** Présence réelle d'un jour d'un site. */
    private record Reelle(UUID site, LocalDate jour, int nombre) {
    }

    /** Cédule lue, l'effectif de son contingent. */
    private record CeduleLue(Cedule cedule, int effectif) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; ≤ 366 jours ; une requête des présences réelles, une des cédules")
    public Map<UUID, PresencesConvivesPublieesVue> presences(LocataireId locataire, Demande demande) {
        verifier(demande);
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, Map<LocalDate, Integer>> reelles = jdbc.sql(REELLES).param("locataire", locataire.valeur())
                .param("sites", demande.sites()).param("du", demande.du()).param("au", demande.au())
                .query((ligne, rang) -> new Reelle(ligne.getObject("site_id", UUID.class), ligne.getObject("jour", LocalDate.class),
                        ligne.getInt("nombre"))).list().stream()
                .collect(Collectors.groupingBy(Reelle::site, Collectors.toMap(Reelle::jour, Reelle::nombre)));
        Map<UUID, List<CeduleLue>> cedules = jdbc.sql(CEDULES).param("locataire", locataire.valeur()).param("sites", demande.sites())
                .param("au", demande.au()).query((ligne, rang) -> cedule(locataire, ligne)).list().stream()
                .collect(Collectors.groupingBy(lue -> lue.cedule().site().valeur()));
        int repas = repasOfferts(locataire);
        Set<UUID> sites = new LinkedHashSet<>(reelles.keySet());
        sites.addAll(cedules.keySet());
        Map<UUID, PresencesConvivesPublieesVue> parSite = new LinkedHashMap<>();
        sites.forEach(site -> parSite.put(site, decompte(cedules.getOrDefault(site, List.of()), repas, demande,
                reelles.getOrDefault(site, Map.of()))));
        return parSite;
    }

    private static void verifier(Demande demande) {
        if (demande.sites().size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture des présences");
        }
        if (demande.au().isBefore(demande.du()) || ChronoUnit.DAYS.between(demande.du(), demande.au()) >= JOURS_MAXIMUM) {
            throw new IllegalArgumentException("une période de 1 à " + JOURS_MAXIMUM + " jours");
        }
    }

    private static PresencesConvivesPublieesVue decompte(List<CeduleLue> lues, int repas, Demande demande,
                                                         Map<LocalDate, Integer> reelles) {
        Map<ContingentId, Integer> effectifs = new HashMap<>();
        lues.forEach(lue -> effectifs.put(lue.cedule().contingent(), lue.effectif()));
        ConvivesSite.Decompte decompte = new ConvivesSite(lues.stream().map(CeduleLue::cedule).toList(), effectifs, repas)
                .decompter(demande.du(), demande.au(), reelles);
        return new PresencesConvivesPublieesVue(decompte.reelles(), decompte.prevues(), decompte.joursPrevus());
    }

    private int repasOfferts(LocataireId locataire) {
        return (int) types.types(locataire, TypesPrevision.ROLE_REPAS).orElse(List.of()).stream()
                .filter(TypePrevisionVue::estEnVigueur).count();
    }

    private static CeduleLue cedule(LocataireId locataire, ResultSet ligne) throws SQLException {
        return new CeduleLue(new Cedule(new CeduleId(ligne.getObject("id", UUID.class)), locataire, new Cedule.Affectation(
                new ContingentId(ligne.getObject("contingent_id", UUID.class)), new SiteId(ligne.getObject("site_id", UUID.class))),
                new Rotation(ligne.getInt("jours_presents"), ligne.getInt("jours_absents")),
                ligne.getObject("premiere_arrivee", LocalDate.class)), ligne.getInt("effectif"));
    }
}
