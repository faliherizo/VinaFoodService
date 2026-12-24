package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Photo de non-conformité d'un article (VF-91) : identifiant, type de média, taille en octets, dépôt. Le contenu se lit à part. */
public record PhotoConstatReponse(UUID id, String typeMedia, int taille, Instant deposeeLe) {
}
