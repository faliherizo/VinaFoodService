package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.Map;
import java.util.UUID;

/** Valeur d'un catalogue désigné (motif, périodicité, unité) : identifiant, code, libellés par langue, vigueur. */
public record ReferenceInventaireReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
