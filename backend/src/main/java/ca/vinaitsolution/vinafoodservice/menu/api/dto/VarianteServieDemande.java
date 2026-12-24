package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Variante servie d'un mets du repas (VF-89) : le mets (parmi les choix) et ses composantes choisies ; aucune : la composition prévue. */
public record VarianteServieDemande(UUID recetteId, List<SubstitutionDemande> substitutions) {
}
