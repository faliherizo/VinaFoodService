package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Réglage de la connexion locale du tenant ; une valeur absente est refusée sur son champ. */
public record ParametresConnexionLocaleDemande(Boolean estActive, Integer essaisMaximum, Integer verrouillageMinutes,
                                               Integer validiteLienMinutes, Integer longueurMinimale) {
}
