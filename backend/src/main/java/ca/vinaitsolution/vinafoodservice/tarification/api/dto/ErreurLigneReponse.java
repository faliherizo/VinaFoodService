package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

/** Erreur d'une ligne : colonne fautive (nulle pour la ligne entière) et code du message. */
public record ErreurLigneReponse(String colonne, String code) {
}
