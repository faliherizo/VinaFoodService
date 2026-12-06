package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

/** Commande envoyée à réceptionner et l'état de sa réception : {@code A_RECEVOIR}, {@code EN_COURS} ou {@code ATTESTEE}. */
public record ReceptionResumeReponse(CommandeReponse commande, String etatReception) {
}
