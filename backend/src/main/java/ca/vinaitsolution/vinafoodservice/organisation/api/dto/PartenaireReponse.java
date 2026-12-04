package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.UUID;

/** Organisation partenaire ; {@code numeroExterne} est nul s'il n'est pas connu. */
public record PartenaireReponse(UUID id, String code, String nom, String nature, String numeroExterne) {
}
