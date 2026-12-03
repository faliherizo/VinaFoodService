package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.UUID;

public record UniteReponse(UUID id, UUID installationId, String code, String nom) {
}
