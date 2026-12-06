package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/**
 * Correspondance à définir (VF-27) : type ({@code CENTRE_COUTS}, {@code FOURNISSEUR}, {@code ARTICLE}), code du système comptable et
 * identifiant interne désigné (site, fournisseur ou denrée).
 */
public record CorrespondanceComptableDemande(String type, String code, UUID interne) {
}
