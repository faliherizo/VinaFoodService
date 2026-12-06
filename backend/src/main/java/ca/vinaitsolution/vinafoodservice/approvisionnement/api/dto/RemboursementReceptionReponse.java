package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Demande de remboursement figée à l'attestation : numéro, montant, émission, retours. */
public record RemboursementReceptionReponse(String numero, BigDecimal montant, Instant emiseLe, List<RetourReceptionReponse> retours) {

    public RemboursementReceptionReponse {
        retours = List.copyOf(retours);
    }
}
