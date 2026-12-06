package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Prise en cours d'un site ; {@code commenceePar} : nom affiché, {@code null} s'il est inconnu. */
public record PriseEnCoursReponse(UUID id, UUID periodiciteId, Instant commenceeLe, String commenceePar) {
}
