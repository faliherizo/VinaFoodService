package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.time.Instant;
import java.util.UUID;

/** Photo de non-conformité telle que lue avec sa réception (VF-91) : identifiant, denrée, type de média, taille, dépôt. */
public record PhotoConstatVue(UUID id, UUID denree, String typeMedia, int taille, Instant deposeeLe) {
}
