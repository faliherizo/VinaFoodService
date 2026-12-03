package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Un groupe de l'annuaire donnera ce rôle du tenant (EF-31). Journalisée (MT-05). */
public record AjouterCorrespondanceCommande(LocataireId locataire, String groupe, UUID roleId) {
}
