package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Nouvelle organisation partenaire : nature saisie en texte, validée par le domaine. */
public record CreerPartenaireCommande(LocataireId locataire, String nature, String code, String nom, Optional<String> numeroExterne) {
}
