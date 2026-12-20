package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-51, rapports de coûts) : la valorisation du journal des mouvements de plusieurs sites, lue en une
 * requête agrégée. La valeur théorique d'un site à un instant est la somme des valeurs figées de ses mouvements antérieurs (coût moyen
 * pondéré, ADR 0124) ; la consommation entre deux instants est la valeur des sorties de production et des pertes. Un site sans
 * mouvement est absent. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface ValorisationInventairePubliee {

    /** Permission qui ouvre la lecture de l'inventaire d'un site (le lecteur la vérifie). */
    String PERMISSION_LECTURE = "inventaire.lire";

    /** Au plus {@value #SITES_MAX} sites par lecture. */
    int SITES_MAX = 200;

    /**
     * Valeur théorique de chaque site juste avant l'instant {@code jusqua}.
     *
     * @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua);

    /**
     * Valeur consommée de chaque site, de l'instant {@code depuis} inclus à {@code jusqua} exclu, positive.
     *
     * @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    Map<UUID, BigDecimal> consommations(LocataireId locataire, Fenetre fenetre);

    /** Sites lus et instants, du premier inclus au second exclu. */
    record Fenetre(Set<UUID> sites, Instant depuis, Instant jusqua) {

        public Fenetre {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(depuis, "depuis");
            Objects.requireNonNull(jusqua, "jusqua");
        }
    }
}
