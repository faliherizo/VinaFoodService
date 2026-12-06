package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.util.UUID;

/** Correspondance entre un code du système comptable et un identifiant interne (VF-27). */
public record CorrespondanceComptableReponse(String type, String code, UUID interne) {
}
