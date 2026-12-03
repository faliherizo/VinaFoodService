package ca.vinaitsolution.vinafoodservice.identite.api.dto;

import java.util.List;
import java.util.UUID;

/** Permissions triées pour un affichage stable. */
public record RoleReponse(UUID id, String code, String nom, List<String> permissions) {
}
