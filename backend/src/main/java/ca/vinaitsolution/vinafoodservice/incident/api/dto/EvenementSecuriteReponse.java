package ca.vinaitsolution.vinafoodservice.incident.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Événement de sécurité : origine, statut, rubriques, rapport et clôture (nuls tant qu'il est ouvert). */
public record EvenementSecuriteReponse(UUID id, String nature, String acteurEnCause, Instant signaleLe, String statut, RubriquesDemande rubriques,
                                       RapportDemande rapport, Instant closLe) {
}
