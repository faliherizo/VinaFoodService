package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Désignation du catalogue des types d'installation ; vide = plus aucun catalogue désigné. */
public record DesignerCatalogueTypesCommande(LocataireId locataire, Optional<UUID> catalogue) {
}
