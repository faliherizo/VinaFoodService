package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;
import java.util.UUID;

/** Variante servie d'un mets (VF-89) : le mets et ses composantes choisies, par rang croissant. */
public record VarianteServieReponse(UUID recetteId, List<SubstitutionReponse> substitutions) {
}
