package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.DemandeDeCoutTropVaste;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Port publié par le coût de revient (VF-24, ADR 0128) : le coût par portion de recettes à chaque site demandé, la
 * <strong>version</strong> de chaque recette prise en vigueur à un jour et les <strong>prix</strong> à un autre, chiffré comme l'écran
 * du coût (ADR 0116). Il sépare, dans une variation, la part due aux prix de celle due à la composition. Tous les sites sont lus en
 * une fois (VF-81, ADR 0163) : compositions, fournisseurs des sites, denrées, offres et bornes une seule fois chacun, puis chaque site
 * chiffré sur les offres de ses seuls fournisseurs. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne
 * ({@link CoutsPublies#PERMISSION_LECTURE}). Une recette sans version en vigueur au jour de la version n'est pas rendue.
 */
public interface CoutsHistoriques {

    /** Sites chiffrés au plus par demande. */
    int SITES_MAX = 200;

    /**
     * Jour de la version, jour des prix et recettes à chiffrer à chaque site.
     *
     * @throws DemandeDeCoutTropVaste au-delà de {@value CoutsPublies#RECETTES_MAX} recettes distinctes : refus explicite, jamais tronqué
     * @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites
     */
    record DemandeSites(LocalDate jourVersion, LocalDate jourPrix, Map<UUID, Set<UUID>> recettes) {

        public DemandeSites {
            Objects.requireNonNull(jourVersion, "jourVersion");
            Objects.requireNonNull(jourPrix, "jourPrix");
            recettes = recettes.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey,
                    entree -> Set.copyOf(entree.getValue())));
            if (recettes.size() > SITES_MAX) {
                throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par demande de coûts");
            }
            if (recettes.values().stream().flatMap(Collection::stream).distinct().count() > CoutsPublies.RECETTES_MAX) {
                throw new DemandeDeCoutTropVaste();
            }
        }

        /** Les recettes de tous les sites, chacune une fois. */
        public Set<UUID> toutes() {
            return recettes.values().stream().flatMap(Collection::stream).collect(Collectors.toSet());
        }
    }

    /** Coûts par site : un site sans recette chiffrée rend une liste vide ; un site non demandé est absent. */
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 500 recettes distinctes ; chaque source lue une fois pour tous les sites")
    Map<UUID, List<CoutPublieVue>> coutsDesSites(LocataireId locataire, DemandeSites demande);
}
