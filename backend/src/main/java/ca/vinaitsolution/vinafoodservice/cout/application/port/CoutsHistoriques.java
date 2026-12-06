package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le coût de revient (VF-24, ADR 0128) : le coût par portion de recettes au site, la <strong>version</strong> de
 * chaque recette prise en vigueur à un jour et les <strong>prix</strong> à un autre, chiffré comme l'écran du coût (ADR 0116). Il
 * sépare, dans une variation, la part due aux prix de celle due à la composition. Aucune portée d'utilisateur n'est appliquée : le
 * lecteur vérifie la sienne ({@link CoutsPublies#PERMISSION_LECTURE}). Une recette sans version en vigueur au jour de la version
 * n'est pas rendue.
 */
public interface CoutsHistoriques {

    /** Site, jour de la version, jour des prix et recettes (découpées par lots de {@value CoutsPublies#RECETTES_MAX}). */
    record Demande(UUID site, LocalDate jourVersion, LocalDate jourPrix, Set<UUID> recettes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jourVersion, "jourVersion");
            Objects.requireNonNull(jourPrix, "jourPrix");
            recettes = Set.copyOf(recettes);
        }
    }

    List<CoutPublieVue> couts(LocataireId locataire, Demande demande);
}
