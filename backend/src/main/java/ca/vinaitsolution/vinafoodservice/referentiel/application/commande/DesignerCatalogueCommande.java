package ca.vinaitsolution.vinafoodservice.referentiel.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Désignation du catalogue d'un rôle (ST-13 bis) ; catalogue vide : la désignation est retirée. */
public record DesignerCatalogueCommande(LocataireId locataire, String role, Optional<UUID> catalogue) {
}
