package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Pièce jointe d'une demande (VF-41) : nom affiché, type de média reconnu, taille en octets, empreinte SHA-256 et dépôt. */
public record PieceJointeReponse(UUID id, String nom, String typeMedia, int taille, String empreinte, String deposeePar, Instant deposeeLe) {
}
