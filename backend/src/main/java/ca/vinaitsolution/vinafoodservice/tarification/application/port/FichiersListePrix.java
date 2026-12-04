package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;

import java.util.List;

/**
 * Fichier d'une liste de prix (couche anticorruption vers le module integration) : colonnes {@code code_produit} et {@code prix},
 * contrôlé aux frontières (taille, encodage, en-tête, lignes, formules).
 */
public interface FichiersListePrix {

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur le champ {@code fichier} si le
     *                                                                                      fichier entier est refusé
     */
    List<LigneSaisie> lire(byte[] contenu);
}
