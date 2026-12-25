package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.LocalDate;

/** Réception précédente de la commande (VF-91) : rang, bon de livraison, jour et attestation. */
public record LivraisonPrecedenteReponse(int rang, String numeroBonLivraison, LocalDate livreeLe, ActeReceptionReponse attestee) {
}
