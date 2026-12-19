package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.BilanMetsPublieVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la production (VF-39, contrôle « servi supérieur au produit », EF-63) : le bilan de chaque mets dont la production
 * est saisie, sur des sites et des jours, regroupé par site. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface BilansMetsPublies {

    /** Bilans rendus au plus par lecture (200 sites × 31 jours × 4 repas × 8 mets). */
    int LIGNES_MAX = 200_000;

    /**
     * Bilans des mets produits, chaque liste triée par jour, type de repas puis mets ; un site sans production saisie est absent.
     *
     * @throws IllegalArgumentException au-delà de {@value #LIGNES_MAX} bilans : refus explicite, jamais une lecture tronquée
     */
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 200 000 bilans de mets")
    Map<UUID, List<BilanMetsPublieVue>> bilans(LocataireId locataire, Demande demande);

    /** Sites et jours lus, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
