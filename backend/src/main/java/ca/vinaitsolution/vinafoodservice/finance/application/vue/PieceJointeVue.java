package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.time.Instant;
import java.util.UUID;

/** Pièce jointe d'une demande (VF-41) : nom affiché, type de média, taille, empreinte SHA-256, dépôt. */
public record PieceJointeVue(UUID id, String nom, String typeMedia, int taille, String empreinte, String deposeePar, Instant deposeeLe) {
}
