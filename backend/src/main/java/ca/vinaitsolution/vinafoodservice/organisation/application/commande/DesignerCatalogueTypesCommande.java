package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Désignation des catalogues des types de site et de lieu de stockage ; vide = plus aucun catalogue désigné pour l'usage. */
public record DesignerCatalogueTypesCommande(LocataireId locataire, Optional<UUID> typesSite, Optional<UUID> typesLieux) {
}
