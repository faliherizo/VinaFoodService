package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Fait à envoyer au système comptable, remis par la finance au port publié {@code EnvoisComptables} (VF-27) : types neutres. Nature,
 * fait d'origine et sa référence, site imputé, fournisseur, date d'effet, montant positif et devise.
 */
public record EcritureComptableVue(Nature nature, PieceComptable piece, ImputationComptable imputation, SommeComptable somme) {

    /** Engagement d'une commande émise, demande de crédit ou de charge émise. */
    public enum Nature {
        ENGAGEMENT,
        DEMANDE_CREDIT,
        DEMANDE_CHARGE
    }

    /** Fait d'origine, référence lisible et date d'effet. */
    public record PieceComptable(UUID fait, String reference, LocalDate date) {
    }

    /** Site imputé et fournisseur. */
    public record ImputationComptable(UUID site, UUID fournisseur) {
    }

    /** Montant et devise. */
    public record SommeComptable(BigDecimal montant, String devise) {
    }

    public EcritureComptableVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(piece, "piece");
        Objects.requireNonNull(imputation, "imputation");
        Objects.requireNonNull(somme, "somme");
    }
}
