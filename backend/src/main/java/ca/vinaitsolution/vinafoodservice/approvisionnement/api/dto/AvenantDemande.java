package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Avenant à un bon envoyé : motif et nouvelles quantités commandées de lignes de la commande (VF-92). */
public record AvenantDemande(String motif, List<LigneAvenantDemande> lignes) {

    /** Denrée de la commande et sa nouvelle quantité commandée. */
    public record LigneAvenantDemande(UUID denreeId, BigDecimal quantite) {
    }
}
