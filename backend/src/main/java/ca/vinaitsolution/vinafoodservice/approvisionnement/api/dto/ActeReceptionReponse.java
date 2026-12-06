package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.Instant;

/** Acte daté de la réception : sujet de la personne, instant. */
public record ActeReceptionReponse(String par, Instant le) {
}
