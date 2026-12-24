package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Repas composé d'un jour du cycle : ses mets dans l'ordre servi et les variantes servies (VF-89). */
public record RepasReponse(int jour, UUID typeRepasId, List<MetsServiReponse> choix, List<VarianteServieReponse> variantes) {
}
