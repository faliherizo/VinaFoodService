package ca.vinaitsolution.vinafoodservice.retention.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Opération consignée : catégorie, famille, opération, date limite appliquée, volume, moment, auteur (MT-08 b et c). */
public record PurgeReponse(UUID id, String categorie, String famille, String operation, Instant avant, int detruites, Instant executeeLe,
                           String acteur) {
}
