package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Préfacture d'un tenant pour une période (MT-10 c) : lignes, taxes, totaux, validation. */
public record PrefactureVue(UUID id, String periode, TenantVue tenant, List<LigneVue> lignes, List<TaxeLigneVue> taxes,
                            Totaux totaux, Optional<ValidationVue> validation) {

    public PrefactureVue {
        lignes = List.copyOf(lignes);
        taxes = List.copyOf(taxes);
    }

    /** Tenant tel qu'il figure sur la préfacture. */
    public record TenantVue(UUID id, String code, String nom) {
    }

    /** Ligne : nature (code stable), référence, quantité, prix unitaire, montant. */
    public record LigneVue(String type, String reference, long quantite, BigDecimal prixUnitaire, BigDecimal montant) {
    }

    /** Taxe appliquée et son montant. */
    public record TaxeLigneVue(String code, String libelle, BigDecimal taux, BigDecimal montant) {
    }

    public record Totaux(BigDecimal sousTotal, BigDecimal total) {
    }

    public record ValidationVue(String par, Instant le) {
    }
}
