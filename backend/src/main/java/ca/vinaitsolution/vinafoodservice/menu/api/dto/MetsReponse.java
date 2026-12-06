package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Mets du bottin, ses familles d'aliments et la version de ce classement (0 : jamais classé). */
public record MetsReponse(UUID id, String nom, UUID typePlatId, List<UUID> familles, long version) {
}
