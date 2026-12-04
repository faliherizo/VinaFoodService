package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.UUID;

public record RotationReponse(UUID contingentId, String nom, int joursPresents, int joursAbsents) {
}
