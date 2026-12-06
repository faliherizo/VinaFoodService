package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.LecturePortionsTropVaste;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la production (VF-17) : les portions <strong>servies</strong> de chaque mets, par jour et par repas, sur un site et
 * une période — l'observation de la popularité des plats (EF-23). Seuls les mets dont le service est saisi sont rendus. Aucune
 * portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface PortionsServiesPubliees {

    /** Lignes rendues au plus par lecture (730 jours × 4 repas × 8 mets, arrondi). */
    int LIGNES_MAX = 25_000;

    /**
     * Portions servies, triées par jour, type de repas puis mets.
     *
     * @throws LecturePortionsTropVaste au-delà de {@value #LIGNES_MAX} lignes : refus explicite, jamais une lecture tronquée
     */
    List<PortionServieVue> servies(LocataireId locataire, Demande demande);

    /** Site, période (du premier au dernier jour inclus) et types de repas lus (vide : tous). */
    record Demande(UUID site, LocalDate du, LocalDate au, Set<UUID> typesRepas) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
            typesRepas = Set.copyOf(typesRepas);
        }
    }

    /**
     * Portions servies de plusieurs sites en une lecture (VF-34b, ADR 0163), regroupées par site, chaque liste triée par jour, type
     * de repas puis mets ; un site sans service saisi est absent.
     *
     * @throws LecturePortionsTropVaste au-delà de {@value #LIGNES_MAX} lignes pour un site : refus explicite, jamais une lecture tronquée
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 25 000 lignes de mets servis")
    Map<UUID, List<PortionServieVue>> serviesDesSites(LocataireId locataire, DemandeSites demande);

    /** Sites et période (du premier au dernier jour inclus), tous types de repas. */
    record DemandeSites(Set<UUID> sites, LocalDate du, LocalDate au) {

        public DemandeSites {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
