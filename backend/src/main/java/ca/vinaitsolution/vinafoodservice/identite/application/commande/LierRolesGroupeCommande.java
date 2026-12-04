package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;

import java.util.List;
import java.util.UUID;

/**
 * L'administration ({@code demandeur}) lie ces rôles du tenant au groupe provisionné (ENF-09) ; liste nulle refusée. Le demandeur est
 * porté pour la séparation des pouvoirs (ADR 0037). Journalisée.
 */
public record LierRolesGroupeCommande(LocataireId locataire, Acteur demandeur, GroupeProvisionneId groupe, List<UUID> roleIds) {
}
