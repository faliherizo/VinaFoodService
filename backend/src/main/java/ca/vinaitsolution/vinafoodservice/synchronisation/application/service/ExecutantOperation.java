package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Optional;

/**
 * Exécutant d'un type de saisie (stratégie, ADR 0153) : délègue à la commande publiée du module cible. Un type ajouté s'inscrit au
 * registre de l'assemblage, sans modifier le gestionnaire.
 */
public interface ExecutantOperation {

    TypeOperation type();

    /**
     * @return la version de la ressource après la saisie, si elle en porte une
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus ou conflit du module cible
     * @throws IllegalArgumentException si la charge n'est pas de son type
     */
    Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur);
}
