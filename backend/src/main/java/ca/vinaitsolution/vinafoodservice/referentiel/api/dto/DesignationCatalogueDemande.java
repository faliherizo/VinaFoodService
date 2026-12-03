package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.util.UUID;

/** Corps de {@code POST /api/v1/referentiels/designations} : rôle et catalogue (absent : désignation retirée). */
public record DesignationCatalogueDemande(String role, UUID catalogueId) {
}
