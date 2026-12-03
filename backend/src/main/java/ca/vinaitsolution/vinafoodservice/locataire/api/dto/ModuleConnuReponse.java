package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.util.List;

/** Module de la plateforme : code, appartenance au socle (toujours compris), modules requis. */
public record ModuleConnuReponse(String code, boolean estSocle, List<String> dependances) {
}
