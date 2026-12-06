package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.Map;
import java.util.UUID;

/** Type de plat du catalogue désigné pour les recettes, libellé par langue, retiré compris (VF-17). */
public record TypePlatPopulariteReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
