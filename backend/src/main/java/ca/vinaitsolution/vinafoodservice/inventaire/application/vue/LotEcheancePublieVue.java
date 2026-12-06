package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Lot publié aux alertes (VF-14) : denrée et son nom, numéro du fournisseur, péremption, quantité restante et son unité. */
public record LotEcheancePublieVue(UUID id, UUID denreeId, String nomDenree, Optional<String> numero, LocalDate peremption,
                                   Quantite restant) {

    /** Quantité et unité. */
    public record Quantite(BigDecimal valeur, UUID uniteId) {

        public Quantite {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(uniteId, "uniteId");
        }
    }

    public LotEcheancePublieVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(nomDenree, "nomDenree");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(restant, "restant");
    }
}
