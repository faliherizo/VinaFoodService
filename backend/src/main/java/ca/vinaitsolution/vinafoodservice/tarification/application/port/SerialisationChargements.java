package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.function.Supplier;

/**
 * Sérialise les chargements d'un même fournisseur (VF-03c, ADR 0112) : le traitement lit les prix en vigueur, contrôle les lignes et
 * ajoute la liste dans une seule transaction, sous un verrou propre au couple (tenant, fournisseur). Deux chargements du même
 * couple se succèdent ; deux couples distincts ne s'attendent pas. Une exception du traitement annule toutes ses écritures.
 */
public interface SerialisationChargements {

    /**
     * @throws ChargementEnCours si le verrou n'est pas obtenu dans le délai d'attente
     */
    <T> T sousVerrou(LocataireId locataire, FournisseurId fournisseur, Supplier<T> traitement);
}
