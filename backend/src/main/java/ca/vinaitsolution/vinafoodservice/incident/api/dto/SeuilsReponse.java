package ca.vinaitsolution.vinafoodservice.incident.api.dto;

/** Seuils appliqués et s'ils sont ceux de la plateforme. */
public record SeuilsReponse(int seuil, long fenetreMinutes, boolean estParDefaut) {
}
