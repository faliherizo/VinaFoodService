package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Fournisseurs et sites visibles, par code, et le périmètre de l'utilisateur (ADR 0139) : {@code TENANT} (tout le tenant),
 * {@code FOURNISSEUR} (ses listes de prix), {@code SITES} (prix et contrats de ses sites).
 */
public record ReferencesTarificationReponse(List<OrganisationReferenceReponse> fournisseurs, List<OrganisationReferenceReponse> sites,
                                            @Schema(allowableValues = {"TENANT", "FOURNISSEUR", "SITES"}) String perimetre) {
}
