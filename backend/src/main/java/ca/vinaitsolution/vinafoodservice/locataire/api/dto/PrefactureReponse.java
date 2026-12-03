package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Préfacture d'un tenant (MT-10 c) ; {@code valideePar} et {@code valideeLe} nuls pour un brouillon. */
public record PrefactureReponse(UUID id, String periode, UUID locataire, String codeLocataire, String nomLocataire, List<Ligne> lignes,
                                List<Taxe> taxes, BigDecimal sousTotal, BigDecimal total, String valideePar, Instant valideeLe) {

    /** Ligne : nature ({@code ABONNEMENT}, {@code LICENCES_EN_SUS}, {@code MODULE_OPTIONNEL}), référence, quantité, prix, montant. */
    @Schema(name = "LignePrefacture")
    public record Ligne(String type, String reference, long quantite, BigDecimal prixUnitaire, BigDecimal montant) {
    }

    /** Taxe appliquée et son montant. */
    public record Taxe(String code, String libelle, BigDecimal taux, BigDecimal montant) {
    }
}
