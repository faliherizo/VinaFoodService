package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Définit l'objet interne qu'un code comptable désigne (VF-27) : nature, code et identifiant saisis. */
public record DefinirCorrespondanceComptableCommande(LocataireId locataire, String type, String code, Optional<UUID> interne, Acteur auteur) {
}
