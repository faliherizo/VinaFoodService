package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Proposition à chiffrer au site et au jour du service, sans rien enregistrer. */
public record EstimationTraiteurDemande(UUID siteId, LocalDate date, List<ArticleTraiteurDemande> proposition) {
}
