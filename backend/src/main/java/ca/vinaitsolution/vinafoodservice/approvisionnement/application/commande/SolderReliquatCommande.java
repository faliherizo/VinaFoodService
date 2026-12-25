package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Solde du reliquat attendu d'une commande, avec son motif, sur la version lue de la réception (VF-91, EF-41). */
public record SolderReliquatCommande(LocataireId locataire, CommandeId commande, Optional<String> motif, VersionAgregat versionLue,
                                     Acteur auteur) {
}
