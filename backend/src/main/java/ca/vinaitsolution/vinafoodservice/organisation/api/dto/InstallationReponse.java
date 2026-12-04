package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Site ; {@code regionId}, {@code capacite} et {@code typeId} sont absents (null) quand le site n'en a pas ; {@code version}
 * est sa version courante, à renvoyer en {@code If-Match} pour le modifier (ADR 0040).
 */
public record InstallationReponse(UUID id, String code, String nom, LocalDate activeDu, LocalDate activeAu, boolean estActive,
                                  UUID typeId, UUID regionId, String fuseau, Integer capacite, long version) {
}
