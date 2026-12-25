package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;

/**
 * Avenants des commandes du tenant (VF-92 ; écriture en ajout seul ; l'historique se lit par {@code CommandeLecture}, ADR 0003).
 * L'avenant s'inscrit avant l'enregistrement de la commande, dans la même unité de travail : le déclencheur des lignes n'admet le
 * changement d'une commande envoyée que s'il reprend le dernier avenant.
 */
public interface AvenantRepository {

    /**
     * Inscrit l'avenant de la commande et ses lignes changées.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si ce numéro est déjà pris
     */
    void ajouter(CommandeFournisseur commande, Avenant avenant);
}
