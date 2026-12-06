package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/** Attestation de la réception : la case « J'atteste la réception de cette commande » doit être cochée. */
public record AttestationReceptionDemande(Boolean atteste) {
}
