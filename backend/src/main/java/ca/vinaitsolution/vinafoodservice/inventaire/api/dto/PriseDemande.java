package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Nouvelle prise d'inventaire : sa périodicité. */
public record PriseDemande(UUID periodiciteId) {
}
