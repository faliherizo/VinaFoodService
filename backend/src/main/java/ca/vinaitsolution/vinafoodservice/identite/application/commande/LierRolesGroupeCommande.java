package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;

import java.util.List;
import java.util.UUID;

/** L'administration lie ces rôles du tenant au groupe provisionné (ENF-09) ; liste nulle refusée. Journalisée. */
public record LierRolesGroupeCommande(LocataireId locataire, GroupeProvisionneId groupe, List<UUID> roleIds) {
}
