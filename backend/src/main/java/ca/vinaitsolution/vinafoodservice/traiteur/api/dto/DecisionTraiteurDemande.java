package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.util.List;

/**
 * Décision du chef : {@code ACCEPTER} (proposition de 1 à 30 articles, message facultatif), {@code REFUSER} ou
 * {@code DEMANDER_PRECISION} (message de 2 à 500 caractères requis).
 */
public record DecisionTraiteurDemande(String decision, String message, List<ArticleTraiteurDemande> proposition) {
}
