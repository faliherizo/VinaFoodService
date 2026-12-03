package ca.vinaitsolution.vinafoodservice.identite.application.vue;

/** Paramètres de la connexion locale du tenant, tels que l'administrateur des accès les règle. */
public record ParametresConnexionLocaleVue(boolean estActive, int essaisMaximum, int verrouillageMinutes, int validiteLienMinutes,
                                          int longueurMinimale) {
}
