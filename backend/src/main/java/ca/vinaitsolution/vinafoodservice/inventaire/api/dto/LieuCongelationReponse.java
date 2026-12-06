package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Lieu de stockage d'un site proposé à la saisie d'un lot ou d'une congélation. */
public record LieuCongelationReponse(UUID id, String code, String nom) {
}
