package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Popularité relative estimée des choix d'un repas (EF-23, ADR 0104) : le jour de référence, le repas, les types offerts ensemble,
 * la stratégie, l'estimation (parts par type, décroissantes) et ses facteurs. Publiée aux autres modules.
 */
public record PopulariteVue(LocalDate jour, UUID typeRepasId, List<UUID> typesPlat, Estimation estimation, List<Facteur> facteurs) {

    /** Stratégie, estimée ou non, repli, services retenus et parts. */
    public record Estimation(String strategie, boolean estimee, boolean repli, int observations, List<Part> parts) {

        public Estimation {
            Objects.requireNonNull(strategie, "strategie");
            parts = List.copyOf(parts);
        }
    }

    /** Part d'un type de plat, en pourcentage, et son intervalle. */
    public record Part(UUID typePlatId, BigDecimal pourcentage, BigDecimal minimum, BigDecimal maximum) {
    }

    /** Facteur publié : source, critère retenu ou relâché, valeurs. */
    public record Facteur(String source, boolean retenu, List<String> valeurs) {

        public Facteur {
            valeurs = List.copyOf(valeurs);
        }
    }

    public PopulariteVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        typesPlat = List.copyOf(typesPlat);
        Objects.requireNonNull(estimation, "estimation");
        facteurs = List.copyOf(facteurs);
    }
}
