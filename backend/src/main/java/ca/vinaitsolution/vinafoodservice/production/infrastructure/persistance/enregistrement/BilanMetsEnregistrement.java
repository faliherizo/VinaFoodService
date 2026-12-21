package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.enregistrement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Bilan d'un mets tel que lu : ce qui n'est pas saisi (portions servies, surplus, pertes) est nul. */
public record BilanMetsEnregistrement(UUID siteId, LocalDate jour, UUID typeRepasId, UUID recetteId, String nomMets, BigDecimal produite,
                                      BigDecimal servie, BigDecimal surplus, BigDecimal perdues) {
}
