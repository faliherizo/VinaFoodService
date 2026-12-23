package ca.vinaitsolution.vinafoodservice.incident.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Événement de sécurité : origine, facteurs de la détection (nuls pour un événement consigné avant leur publication, ADR 0196), statut,
 * rubriques, rapport et clôture (nuls tant qu'il est ouvert).
 */
public record EvenementSecuriteReponse(UUID id, String nature, String acteurEnCause, Instant signaleLe, String statut,
                                       FacteursDetection facteurs, RubriquesDemande rubriques, RapportDemande rapport, Instant closLe) {

    /** Nombre d'entrées constatées, seuil et fenêtre appliqués. */
    public record FacteursDetection(long nombre, int seuil, long fenetreMinutes) {
    }
}
