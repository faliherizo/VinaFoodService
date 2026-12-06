package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Ligne de facture contrôlée et ses facteurs (ADR 0104) : prix convenu et sa source, quantité reçue, écarts de prix et de quantité,
 * tolérances appliquées, statut, suite proposée et demande non refusée qui porte déjà la ligne. Les facteurs sont nuls quand le
 * contrôle est suspendu (réception non attestée) ou sans prix de référence.
 */
public record LigneControleeReponse(UUID factureId, String factureNumero, UUID fournisseurId, String fournisseurNom, UUID siteId,
                                    String siteNom, LocalDate dateFacture, String commandeNumero, String devise, boolean receptionAttestee,
                                    LocalDate livreeLe, UUID denreeId, String designation, BigDecimal quantiteFacturee,
                                    BigDecimal prixFacture, BigDecimal quantiteRecue, BigDecimal prixConvenu, String sourcePrix,
                                    BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, BigDecimal ecartPrix,
                                    BigDecimal ecartQuantite, BigDecimal ecart, String statut, String suite,
                                    DemandeEnCoursReponse demande) {

    /** Demande non refusée qui porte déjà la ligne. */
    public record DemandeEnCoursReponse(UUID id, String numero, String nature, String etat) {
    }
}
