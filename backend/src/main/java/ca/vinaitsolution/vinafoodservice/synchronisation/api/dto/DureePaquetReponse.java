package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.UUID;

/** Durée de conservation du référentiel du tenant (code ISO 8601). */
public record DureePaquetReponse(UUID id, String code) {
}
