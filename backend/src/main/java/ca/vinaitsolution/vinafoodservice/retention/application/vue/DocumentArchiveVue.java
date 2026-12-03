package ca.vinaitsolution.vinafoodservice.retention.application.vue;

import java.time.Instant;
import java.util.UUID;

/** Document de l'archive tel que listé (MT-08 c) : famille, catégorie, source, date de référence, moment de l'archivage ; sans contenu. */
public record DocumentArchiveVue(UUID id, String famille, String categorie, UUID sourceId, Instant referenceLe, Instant archiveLe) {
}
