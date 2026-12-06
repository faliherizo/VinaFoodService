package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** Réception : quantité reçue de chaque ligne, dans l'ordre des rangs, et motif d'un écart. */
public record ReceptionTransfertDemande(List<LigneRecueDemande> lignes, String motif) {

    /** Quantité reçue (de 0 à la quantité envoyée). */
    public record LigneRecueDemande(BigDecimal quantiteRecue) {
    }
}
