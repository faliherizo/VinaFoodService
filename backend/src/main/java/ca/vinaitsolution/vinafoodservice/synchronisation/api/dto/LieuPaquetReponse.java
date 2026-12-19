package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.UUID;

/** Lieu de stockage du site (congélateur, chambre froide… : type du tenant). */
public record LieuPaquetReponse(UUID id, String code, String nom) {
}
