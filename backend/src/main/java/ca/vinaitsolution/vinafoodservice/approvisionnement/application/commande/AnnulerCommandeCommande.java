package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Annule une commande avec un motif, avant sa réception (VF-92). */
public record AnnulerCommandeCommande(LocataireId locataire, CommandeId commande, Optional<String> motif, VersionAgregat versionLue,
                                      Acteur auteur) {
}
