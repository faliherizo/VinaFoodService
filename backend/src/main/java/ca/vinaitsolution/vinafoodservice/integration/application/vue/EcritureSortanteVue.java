package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Fait prêt à envoyer au système comptable (VF-27, I7, I9), traduit en codes comptables : nature ({@code ENGAGEMENT},
 * {@code DEMANDE_CREDIT}, {@code DEMANDE_CHARGE}), clé d'idempotence, référence, imputation et somme.
 */
public record EcritureSortanteVue(String nature, String cleIdempotence, String reference, ImputationSortante imputation,
                                  SommeSortante somme) {

    /** Centre de coûts, fournisseur comptable et date d'effet. */
    public record ImputationSortante(String centreCouts, String fournisseur, LocalDate date) {
    }

    /** Montant positif et devise. */
    public record SommeSortante(BigDecimal montant, String devise) {
    }

    public EcritureSortanteVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(cleIdempotence, "cleIdempotence");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(imputation, "imputation");
        Objects.requireNonNull(somme, "somme");
    }
}
