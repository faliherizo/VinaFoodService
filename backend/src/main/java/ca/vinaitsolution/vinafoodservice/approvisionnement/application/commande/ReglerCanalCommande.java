package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/** Adresse de l'avis des bons d'un fournisseur (absente : portail seulement), sur la version lue (0 : jamais réglé). */
public record ReglerCanalCommande(LocataireId locataire, FournisseurId fournisseur, Optional<String> courriel, VersionAgregat versionLue,
                                  Acteur auteur) {
}
