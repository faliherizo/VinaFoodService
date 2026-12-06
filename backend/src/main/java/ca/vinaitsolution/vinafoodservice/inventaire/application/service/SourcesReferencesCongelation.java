package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurplusInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;

/**
 * Ce que lit la proposition d'une congélation (VF-12) : référentiels du tenant, surplus de production et registre de congélation
 * (portions déjà congelées). Regroupés pour garder le gestionnaire sous quatre dépendances.
 */
public record SourcesReferencesCongelation(ReferencesInventaire references, SurplusInventaire surplus,
                                           CongelationRepository congelations) {
}
