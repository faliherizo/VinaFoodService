package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Prise d'inventaire ; {@code commenceePar} : nom affiché ou {@code null} ; {@code termineeLe} {@code null} si en cours. */
public record PriseReponse(UUID id, UUID siteId, UUID periodiciteId, String etat, Instant commenceeLe, String commenceePar, Instant termineeLe,
                           long comptees, long aCompter, long aConfirmer, boolean comptageAveugle, int seuilEcart) {
}
