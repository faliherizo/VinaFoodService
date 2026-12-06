package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Quantités recommandées des mets d'un repas d'un site, expliquées (VF-18, EF-25, EF-64 ; ADR 0104, 0138) : les paramètres du
 * tenant, le repas, ses présences prévues (absentes si les types de repas ne sont pas désignés), la popularité de ses choix (absente
 * sans mets connu ou au-delà de 8 types) et chaque mets — ceux du menu approuvé, puis ceux demandés — avec sa quantité (absente pour
 * un mets inconnu ou sans présences prévues).
 */
public record QuantitesRecommandeesVue(Parametres parametres, Repas repas, Optional<PrevisionPresencesVue.Prevision> frequentation,
                                       Optional<PopulariteVue> popularite, List<MetsRecommande> mets) {

    public QuantitesRecommandeesVue {
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(frequentation, "frequentation");
        Objects.requireNonNull(popularite, "popularite");
        mets = List.copyOf(mets);
    }

    /** Stratégie, version et déduction des surplus du tenant. */
    public record Parametres(String strategie, long version, boolean deduireSurplus) {
    }

    /** Jour et type de repas, et si un menu approuvé le sert. */
    public record Repas(LocalDate jour, UUID typeRepasId, boolean menuPublie) {
    }

    /** Un mets : sa recette, son nom et son type s'il est connu, sa présence au menu et sa quantité. */
    public record MetsRecommande(UUID recetteId, Optional<String> nom, Optional<UUID> typePlatId, boolean auMenu,
                                 Optional<Quantite> quantite) {
    }

    /** La quantité recommandée en portions, son intervalle, la part du mets, la stratégie, le repli et les facteurs. */
    public record Quantite(int portions, int minimum, int maximum, BigDecimal part, String strategie, boolean repli,
                           List<Facteur> facteurs) {

        public Quantite {
            facteurs = List.copyOf(facteurs);
        }
    }

    /** Un facteur : sa source, retenu ou non, sa valeur, son effet en portions et les services observés qui le fondent. */
    public record Facteur(String source, boolean retenu, BigDecimal valeur, int effet, int observations) {
    }
}
