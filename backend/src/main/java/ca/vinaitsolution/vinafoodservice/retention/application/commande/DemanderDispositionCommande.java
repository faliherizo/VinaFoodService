package ca.vinaitsolution.vinafoodservice.retention.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Demande la disposition des archives échues d'une catégorie (MT-08 c, règle 4). */
public record DemanderDispositionCommande(LocataireId locataire, Optional<String> categorie, Acteur demandeur) {
}
