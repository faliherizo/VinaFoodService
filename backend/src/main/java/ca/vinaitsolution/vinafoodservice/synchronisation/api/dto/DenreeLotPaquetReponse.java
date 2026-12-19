package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.UUID;

/** Denrée en stock au site qu'on peut inscrire en lot, et son unité principale. */
public record DenreeLotPaquetReponse(UUID denreeId, String nom, UUID uniteId) {
}
