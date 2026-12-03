package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Délai d'inactivité du tenant, en minutes (B.8.3) ; durée absolue propre au tenant, absente s'il s'en remet à la plateforme. */
public record ParametresSessionReponse(int inactiviteMinutes, Integer dureeAbsolueMinutes) {
}
