package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PertesAgregeesVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionsServiesVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la production (VF-24) : portions servies et pertes en vigueur, agrégées par site, repas et mets (ou objet perdu,
 * catégorie et cause, VF-98) sur une fenêtre de jours, pour les rapports de coûts. Aucune portée d'utilisateur n'est appliquée : le lecteur ne demande que les
 * sites de la sienne. Chaque lecture rend au plus {@value #FAITS_MAX} + 1 agrégats : un de plus signale un dépassement, que le
 * lecteur refuse plutôt que de tronquer.
 */
public interface ProductionPubliee {

    /** Agrégats au plus par lecture (le lecteur reçoit un agrégat de plus pour détecter le dépassement). */
    int FAITS_MAX = 20_000;

    /** Rôle du catalogue des types de repas désigné par le tenant, dont les productions portent les valeurs. */
    String ROLE_TYPES_REPAS = ReferencesProduction.ROLE_REPAS;

    /** Rôle du catalogue des catégories de pertes désigné par le tenant (EF-50, VF-98). */
    String ROLE_CATEGORIES_PERTE = ReferencesProduction.ROLE_CATEGORIES;

    /** Rôle du catalogue des causes de pertes désigné par le tenant (EF-50, VF-98). */
    String ROLE_CAUSES_PERTE = ReferencesProduction.ROLE_CAUSES;

    /** Repas exclus au plus par lecture. */
    int EXCLUS_MAX = 20_000;

    /**
     * Sites lus (au plus 200, ceux du référentiel) et jours, bornes incluses ; repas dont les portions servies sont écartées (au plus
     * {@value #EXCLUS_MAX} : production exclue des calculs par le traitement d'une anomalie, VF-39).
     */
    record Fenetre(Set<UUID> sites, LocalDate du, LocalDate au, Set<RepasExclu> exclus) {

        public Fenetre {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
            exclus = Set.copyOf(exclus);
            if (exclus.size() > EXCLUS_MAX) {
                throw new IllegalArgumentException("au plus " + EXCLUS_MAX + " repas exclus par lecture : " + exclus.size());
            }
        }

        public Fenetre(Set<UUID> sites, LocalDate du, LocalDate au) {
            this(sites, du, au, Set.of());
        }
    }

    /** Repas d'un type, à un site et à un jour. */
    record RepasExclu(UUID site, LocalDate jour, UUID typeRepas) {

        public RepasExclu {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
        }

        /** Clé du repas (« site|jour|type »), comparée en base à celle de chaque production. */
        public String cle() {
            return site + "|" + jour + "|" + typeRepas;
        }
    }

    /**
     * Portions servies (saisies) par site, repas et mets, triées par site, repas, mets ; les productions sans servi et celles des
     * repas exclus sont omises.
     */
    List<PortionsServiesVue> portionsServies(LocataireId locataire, Fenetre fenetre);

    /**
     * Pertes en vigueur (non corrigées) par site, repas (facultatif), objet, catégorie et cause ; une correction remplace la perte
     * corrigée, avec sa catégorie et sa cause.
     */
    List<PertesAgregeesVue> pertes(LocataireId locataire, Fenetre fenetre);
}
