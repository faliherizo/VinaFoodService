package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Registre de congélation d'un site téléchargé sur la tablette (VF-40) : durées de conservation du tenant, surplus qu'on peut encore
 * congeler, surplus au congélateur qu'on peut en sortir.
 */
public record CongelationHorsLigneVue(List<Duree> durees, List<SurplusCongelable> congelables, List<SurplusCongele> auCongelateur) {

    /** Durée de conservation du référentiel du tenant (code ISO 8601). */
    public record Duree(UUID id, String code) {

        public Duree {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(code, "code");
        }
    }

    /** Surplus encore utilisable : mets, jour du repas, portions qu'on peut encore congeler. */
    public record SurplusCongelable(UUID surplusId, String nomMets, LocalDate jour, BigDecimal portions) {

        public SurplusCongelable {
            Objects.requireNonNull(surplusId, "surplusId");
            Objects.requireNonNull(portions, "portions");
        }
    }

    /** Surplus au congélateur : inscription, nom, portions restantes, date limite et lieu. */
    public record SurplusCongele(UUID congelationId, String nom, BigDecimal restantes, LocalDate utiliserAuPlusTard, String nomLieu) {

        public SurplusCongele {
            Objects.requireNonNull(congelationId, "congelationId");
            Objects.requireNonNull(restantes, "restantes");
        }
    }

    public CongelationHorsLigneVue {
        durees = List.copyOf(durees);
        congelables = List.copyOf(congelables);
        auCongelateur = List.copyOf(auCongelateur);
    }
}
