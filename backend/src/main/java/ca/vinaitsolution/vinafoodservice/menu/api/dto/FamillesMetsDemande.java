package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Familles d'aliments d'un mets (0 à 5, distinctes). */
public record FamillesMetsDemande(List<UUID> familles) {
}
