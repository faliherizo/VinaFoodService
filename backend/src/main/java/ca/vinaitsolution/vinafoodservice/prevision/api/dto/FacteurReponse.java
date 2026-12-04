package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Facteur déclaré sur un site (VF-16). */
public record FacteurReponse(UUID id, UUID siteId, String nature, UUID typeId, LocalDate du, LocalDate au, int effetPourcentage,
                             String description) {
}
