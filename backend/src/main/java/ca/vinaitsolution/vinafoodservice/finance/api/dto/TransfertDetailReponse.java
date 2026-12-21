package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Transfert, lignes, actes et charge interne ; la version est aussi rendue en {@code ETag}. */
public record TransfertDetailReponse(TransfertReponse transfert, List<LigneTransfertReponse> lignes, ActesTransfertReponse actes,
                                     ChargeInterneReponse chargeInterne, long version) {

    /** Ligne : objet, quantités envoyée et reçue, coût unitaire et valeur ; lots désignés, puis sortis à l'expédition (VF-58). */
    public record LigneTransfertReponse(int rang, UUID objetId, String objetNom, UUID uniteId, BigDecimal quantite,
                                        BigDecimal quantiteRecue, BigDecimal coutUnitaire, BigDecimal valeur, List<LotTransfertReponse> lots) {
    }

    /** Envoi, décision, réception et annulation (personne, instant), motifs d'un refus, d'un écart ou d'une annulation. */
    public record ActesTransfertReponse(ActeTransfertReponse envoi, ActeTransfertReponse decision, String motifRefus,
                                        ActeTransfertReponse reception, String motifEcart, ActeTransfertReponse annulation,
                                        String motifAnnulation) {
    }

    /** Personne (sujet) et instant. */
    public record ActeTransfertReponse(String par, Instant le) {
    }

    /** Charge interne inscrite au site bénéficiaire. */
    public record ChargeInterneReponse(UUID id, BigDecimal montant, UUID typeChargeId, Instant inscriteLe) {
    }
}
