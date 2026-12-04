package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Prévision des présences d'un site, jour par jour et repas par repas (VF-16, CA-5) : la stratégie du tenant et sa version, et
 * pour chaque repas le prévu par les contingents, la prévision, son intervalle, le réel saisi, l'écart et les facteurs.
 */
public record PrevisionPresencesVue(String strategie, long version, boolean typesRepasDesignes, List<Ligne> lignes) {

    public PrevisionPresencesVue {
        lignes = List.copyOf(lignes);
    }

    /** Un repas d'un jour. */
    public record Ligne(LocalDate jour, UUID typeRepasId, int prevu, Prevision prevision, Constat constat) {
    }

    /** La prévision expliquée (ADR 0104). */
    public record Prevision(int valeur, int minimum, int maximum, String strategie, boolean repli, List<Facteur> facteurs) {

        public Prevision {
            facteurs = List.copyOf(facteurs);
        }
    }

    /** Le réel saisi et l'écart réel − prévision, s'il y a un réel. */
    public record Constat(OptionalInt reel, OptionalInt ecart) {
    }

    /** Un facteur publié : sa source, son type déclaré, son détail, sa valeur et son effet en personnes. */
    public record Facteur(String source, Optional<UUID> typeId, String detail, BigDecimal valeur, int effet) {
    }
}
