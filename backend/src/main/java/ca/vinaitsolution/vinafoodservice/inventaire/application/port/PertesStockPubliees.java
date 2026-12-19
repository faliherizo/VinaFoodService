package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PerteStockPublieeVue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par l'inventaire (VF-39, contrôle « perte supérieure au stock », EF-63) : les pertes survenues sur une période dont la
 * quantité dépasse le stock théorique de la denrée juste avant elles, regroupées par site. Aucune portée d'utilisateur n'est
 * appliquée : le lecteur vérifie la sienne.
 */
public interface PertesStockPubliees {

    /** Pertes rendues au plus par lecture. */
    int PERTES_MAX = 20_000;

    /**
     * Pertes supérieures au stock, chaque liste triée par instant ; un site sans telle perte est absent.
     *
     * @throws IllegalArgumentException au-delà de {@value #PERTES_MAX} pertes (jamais une lecture tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; cumul des mouvements de chaque denrée jusqu'à la fin de la période ; ≤ 20 000 pertes")
    Map<UUID, List<PerteStockPublieeVue>> pertesSuperieuresAuStock(LocataireId locataire, Demande demande);

    /** Sites lus et période, de l'instant {@code depuis} inclus à {@code jusqua} exclu. */
    record Demande(Set<UUID> sites, Instant depuis, Instant jusqua) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(depuis, "depuis");
            Objects.requireNonNull(jusqua, "jusqua");
        }
    }
}
