package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;
import java.util.UUID;

/** Fiche d'une recette, sa version d'agrégat (ETag) et l'historique de ses versions. */
public record RecetteReponse(UUID id, String nom, UUID typePlatId, String etat, Integer versionActive, Integer versionBrouillon, long version,
                             List<VersionResumeReponse> versions) {
}
