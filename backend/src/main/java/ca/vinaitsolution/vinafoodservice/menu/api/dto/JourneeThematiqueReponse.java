package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.Map;
import java.util.UUID;

public record JourneeThematiqueReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
