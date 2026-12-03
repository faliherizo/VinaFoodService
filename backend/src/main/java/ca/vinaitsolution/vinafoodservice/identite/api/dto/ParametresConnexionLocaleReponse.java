package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Connexion locale du tenant : active ou non, essais avant verrouillage, durées (minutes), longueur minimale du mot de passe. */
public record ParametresConnexionLocaleReponse(boolean estActive, int essaisMaximum, int verrouillageMinutes, int validiteLienMinutes,
                                               int longueurMinimale) {
}
