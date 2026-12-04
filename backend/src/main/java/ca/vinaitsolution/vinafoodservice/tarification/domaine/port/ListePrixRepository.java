package ca.vinaitsolution.vinafoodservice.tarification.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

import java.util.Optional;

/**
 * Listes de prix du tenant et leurs prix (ajout seul, ADR 0112) : l'enregistrement d'une liste ajoute, dans la même transaction,
 * le prix de chaque ligne qui vient de l'appliquer ({@code APPLIQUEE} au chargement, {@code ACCEPTEE} à l'examen).
 */
public interface ListePrixRepository {

    void ajouter(ListePrix liste);

    Optional<ListePrix> charger(LocataireId locataire, ListePrixId liste);

    /**
     * Enregistre la liste examinée si la version en base est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void mettreAJour(ListePrix liste, VersionAgregat versionLue);
}
