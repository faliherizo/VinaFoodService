package ca.vinaitsolution.vinafoodservice.retention.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Document de l'archive : famille, catégorie, source, date de référence, moment de l'archivage (MT-08 c). */
public record DocumentArchiveReponse(UUID id, String famille, String categorie, UUID sourceId, Instant referenceLe, Instant archiveLe) {
}
