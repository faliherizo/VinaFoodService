package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Filtres du journal des saisies (paramètres de requête) : nature, site, objet, période, page et taille. */
public record JournalSaisiesDemande(String nature, UUID siteId, String objet, LocalDate debut, LocalDate fin, Integer page,
                                    Integer taille) {
}
