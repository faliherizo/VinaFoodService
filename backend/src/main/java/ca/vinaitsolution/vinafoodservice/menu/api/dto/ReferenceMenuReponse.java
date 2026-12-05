package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.Map;
import java.util.UUID;

public record ReferenceMenuReponse(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {
}
