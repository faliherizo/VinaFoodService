package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.util.List;

/** Fournisseurs et sites du tenant, par code. */
public record ReferencesTarificationReponse(List<OrganisationReferenceReponse> fournisseurs, List<OrganisationReferenceReponse> sites) {
}
