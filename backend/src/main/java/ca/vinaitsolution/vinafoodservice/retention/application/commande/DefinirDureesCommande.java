package ca.vinaitsolution.vinafoodservice.retention.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;

/**
 * Durées actives et d'archivage en jours par catégorie (MT-08 b et c) ; une catégorie absente n'a pas de durée (jamais purgée, ou
 * archives jamais échues).
 */
public record DefinirDureesCommande(LocataireId locataire, Map<String, Integer> durees, Map<String, Integer> archivages, Acteur auteur) {
}
