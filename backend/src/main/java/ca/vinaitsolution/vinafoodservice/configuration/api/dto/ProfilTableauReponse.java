package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;
import java.util.UUID;

/** Profil du tableau de bord (VF-52) : sa version est à rendre en {@code If-Match} pour le modifier. */
public record ProfilTableauReponse(UUID id, String nom, int priorite, List<UUID> roles, List<String> indicateurs, long version) {
}
