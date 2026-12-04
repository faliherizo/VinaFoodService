package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Facteur déclaré sur un site : nature (TRAVAUX, EVENEMENT), type, période incluse, effet en pourcentage, description (VF-16). */
public record NouveauFacteurDemande(UUID siteId, String nature, UUID typeId, LocalDate du, LocalDate au, Integer effetPourcentage,
                                   String description) {
}
