package ca.vinaitsolution.vinafoodservice.retention.application.vue;

import java.time.Instant;
import java.util.UUID;

/** Opération consignée telle que lue (MT-08 b et c) : catégorie, famille, opération, date limite, volume, moment, auteur. */
public record PurgeVue(UUID id, Cible cible, Instant avant, int detruites, Instant executeeLe, String acteur) {

    /** Catégorie, sa famille et l'opération. */
    public record Cible(String categorie, String famille, String operation) {
    }
}
