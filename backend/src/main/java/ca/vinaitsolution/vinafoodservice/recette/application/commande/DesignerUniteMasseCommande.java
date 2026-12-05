package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;
import java.util.UUID;

/** Unité du tenant qui vaut un gramme, désignée sur la version lue des paramètres de nutrition. */
public record DesignerUniteMasseCommande(LocataireId locataire, Optional<UUID> uniteMasseId, VersionAgregat versionLue, Acteur auteur) {
}
