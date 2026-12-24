package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/**
 * Attestation de la réception : la case « J'atteste la réception de cette commande » doit être cochée ; {@code reliquatAttendu} (VF-91,
 * facultatif, faux par défaut) garde les quantités restantes attendues pour une livraison suivante.
 */
public record AttestationReceptionDemande(Boolean atteste, Boolean reliquatAttendu) {
}
