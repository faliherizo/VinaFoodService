package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.util.Map;
import java.util.UUID;

/** Type de repas en vigueur, libellé par langue. */
public record TypeRepasPaquetReponse(UUID id, String code, Map<String, String> libelles) {
}
