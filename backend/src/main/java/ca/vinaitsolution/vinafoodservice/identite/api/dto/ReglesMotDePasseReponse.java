package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Longueur minimale du mot de passe de l'organisation ; les autres règles sont fixes (DV-4.6). */
public record ReglesMotDePasseReponse(int longueurMinimale) {
}
