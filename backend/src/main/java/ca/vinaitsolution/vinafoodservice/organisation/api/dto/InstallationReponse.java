package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record InstallationReponse(UUID id, String code, String nom, LocalDate activeDu, LocalDate activeAu,
                                  boolean estActive, UUID typeId) {
}
