package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.UUID;

public record IdentiteExterneReponse(UUID id, String emetteur, String sujetExterne) {
}
