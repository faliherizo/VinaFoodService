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
 * Port publié par la production (VF-24) : portions servies et pertes en vigueur, agrégées par site, repas et mets (ou objet perdu)
 * sur une fenêtre de jours, pour les rapports de coûts. Aucune portée d'utilisateur n'est appliquée : le lecteur ne demande que les
 * sites de la sienne. Chaque lecture rend au plus {@value #FAITS_MAX} + 1 agrégats : un de plus signale un dépassement, que le
 * lecteur refuse plutôt que de tronquer.
 */
public interface ProductionPubliee {

    /** Agrégats au plus par lecture (le lecteur reçoit un agrégat de plus pour détecter le dépassement). */
    int FAITS_MAX = 20_000;

    /** Rôle du catalogue des types de repas désigné par le tenant, dont les productions portent les valeurs. */
    String ROLE_TYPES_REPAS = ReferencesProduction.ROLE_REPAS;

    /** Sites lus (au plus 200, ceux du référentiel) et jours, bornes incluses. */
    record Fenetre(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Fenetre {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }

    /** Portions servies (saisies) par site, repas et mets, triées par site, repas, mets ; les productions sans servi sont omises. */
    List<PortionsServiesVue> portionsServies(LocataireId locataire, Fenetre fenetre);

    /** Pertes en vigueur (non corrigées) par site, repas (facultatif) et objet ; une correction remplace la perte corrigée. */
    List<PertesAgregeesVue> pertes(LocataireId locataire, Fenetre fenetre);
}
