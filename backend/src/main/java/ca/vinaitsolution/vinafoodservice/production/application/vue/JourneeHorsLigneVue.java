package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Journée de production d'un site téléchargée sur la tablette (VF-40) : types de repas en vigueur, productions du jour avec leur
 * dernière saisie (instant lu, pour reconnaître un conflit), seuil d'écart du tenant au-delà duquel un motif est exigé.
 */
public record JourneeHorsLigneVue(LocalDate jour, List<TypeRepas> typesRepas, List<ProductionDuJour> productions,
                                  int seuilEcartPourcentage) {

    /** Type de repas en vigueur : identifiant, code et libellés par langue. */
    public record TypeRepas(UUID id, String code, Map<String, String> libelles) {

        public TypeRepas {
            Objects.requireNonNull(id, "id");
            libelles = Map.copyOf(libelles);
        }
    }

    /** Production d'un mets à un repas : portions et instant de la dernière saisie. */
    public record ProductionDuJour(UUID typeRepasId, UUID recetteId, String nomMets, Portions portions, Instant saisieLe) {

        public ProductionDuJour {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(recetteId, "recetteId");
            Objects.requireNonNull(portions, "portions");
            Objects.requireNonNull(saisieLe, "saisieLe");
        }
    }

    /** Portions planifiées, produites et servies. */
    public record Portions(BigDecimal planifiee, Optional<BigDecimal> produite, Optional<BigDecimal> servie) {

        public Portions {
            Objects.requireNonNull(planifiee, "planifiee");
            Objects.requireNonNull(produite, "produite");
            Objects.requireNonNull(servie, "servie");
        }
    }

    public JourneeHorsLigneVue {
        Objects.requireNonNull(jour, "jour");
        typesRepas = List.copyOf(typesRepas);
        productions = List.copyOf(productions);
    }
}
