package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Demande de crédit ou de charge, son motif, ses lignes et leurs facteurs (ADR 0104), et les actes de son cycle de vie. */
public record DemandeAjustementDetailReponse(DemandeAjustementReponse demande, String motif, List<LigneAjustementReponse> lignes,
                                             ActesAjustementReponse actes) {

    /** Ligne retenue : montant et facteurs de l'écart figés à la préparation. */
    public record LigneAjustementReponse(UUID denreeId, String designation, BigDecimal montant, FacteursAjustementReponse facteurs) {
    }

    /** Facteurs de l'écart. */
    public record FacteursAjustementReponse(BigDecimal prixConvenu, BigDecimal prixFacture, BigDecimal quantiteFacturee,
                                            BigDecimal quantiteRecue, String sourcePrix, BigDecimal ecartPrix, BigDecimal ecartQuantite) {
    }

    /** Préparation, émission, réponse du fournisseur et règlement (nuls tant qu'ils n'ont pas eu lieu). */
    public record ActesAjustementReponse(DemandeAjustementReponse.ActeAjustementReponse preparation,
                                         DemandeAjustementReponse.ActeAjustementReponse emission, ReponseAjustementReponse reponse,
                                         DemandeAjustementReponse.ActeAjustementReponse reglement) {
    }

    /**
     * Réponse du fournisseur et son canal : {@code CONSIGNEE} par l'acheteur, ou {@code PORTAIL_FOURNISSEUR} (ADR 0174) ; montant accepté
     * d'une acceptation partielle, nul sinon (ADR 0209).
     */
    public record ReponseAjustementReponse(String par, Instant le, boolean acceptee, String motifRefus, String canal,
                                           BigDecimal montantAccepte) {
    }
}
