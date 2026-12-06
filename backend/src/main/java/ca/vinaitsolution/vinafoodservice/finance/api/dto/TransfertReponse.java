package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Transfert listé (maquette 19) : nature, sites, état, valeur envoyée, charge interne inscrite et contenu résumé. */
public record TransfertReponse(UUID id, String numero, String nature, UUID siteEmetteurId, UUID siteBeneficiaireId, UUID typeChargeId,
                               String etat, BigDecimal valeur, BigDecimal chargeInterne, ContenuTransfertReponse contenu,
                               Instant envoyeLe) {

    /** Première ligne (objet, quantité, unité éventuelle) et nombre de lignes. */
    public record ContenuTransfertReponse(String premierObjet, BigDecimal premiereQuantite, UUID premiereUniteId, int nombreLignes) {
    }
}
