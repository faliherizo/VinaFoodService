package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

/** Adresse où le résident veut être avisé et son consentement explicite, tels que saisis (ADR 0171) ; à valider. */
public record AvisSaisiCommande(String courriel, boolean consentement) {
}
