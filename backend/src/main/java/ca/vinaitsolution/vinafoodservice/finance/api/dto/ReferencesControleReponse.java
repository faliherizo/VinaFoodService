package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Références de l'écran de contrôle des prix : périmètre de l'utilisateur, fournisseurs et sites filtrables, semaine courante. */
public record ReferencesControleReponse(String perimetre, List<FournisseurControleReponse> fournisseurs, List<SiteControleReponse> sites,
                                        String semaineCourante, ParametresReferenceControleReponse parametres) {

    /** Fournisseur filtrable. */
    public record FournisseurControleReponse(UUID id, String nom) {
    }

    /** Site filtrable. */
    public record SiteControleReponse(UUID id, String code, String nom) {
    }

    /** Tolérances en vigueur et devise de tenue du tenant (ADR 0172), proposée à la saisie d'une facture. */
    public record ParametresReferenceControleReponse(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant,
                                                     BigDecimal seuilDoubleControle, String devise, long version) {
    }
}
