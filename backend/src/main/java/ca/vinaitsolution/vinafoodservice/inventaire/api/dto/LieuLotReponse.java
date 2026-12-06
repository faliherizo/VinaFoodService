package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Lieu de stockage d'un lot ; {@code nom} absent si le lieu n'existe plus au site. */
public record LieuLotReponse(UUID id, String nom) {
}
