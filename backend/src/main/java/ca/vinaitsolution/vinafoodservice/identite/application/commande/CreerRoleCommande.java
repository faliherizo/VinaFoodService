package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Set;

public record CreerRoleCommande(LocataireId locataire, String code, String nom, Set<String> permissions) {
}
