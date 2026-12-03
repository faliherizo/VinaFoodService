package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public record ValeurCatalogueReponse(UUID id, UUID catalogueId, String code, Map<String, String> libelles, int ordre,
                                     LocalDate effetDu, LocalDate effetAu, boolean estEnVigueur,
                                     boolean estSuspendue) {
}
