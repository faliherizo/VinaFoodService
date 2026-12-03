package ca.vinaitsolution.vinafoodservice.audit.domaine.port;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Journal de configuration en ajout seul (MT-05). Les trois appels d'une écriture s'exécutent dans la transaction de la commande
 * journalisée : la tête reste verrouillée jusqu'à sa fin.
 */
public interface JournalConfigurationRepository {

    /** Tête de chaîne du tenant, verrouillée jusqu'à la fin de la transaction ; {@link TeteChaine#INITIALE} si le journal est vide. */
    TeteChaine verrouillerTete(LocataireId locataire);

    /** Dernière version de l'objet dans la famille ; 0 s'il n'a jamais été journalisé. */
    int derniereVersion(LocataireId locataire, String famille, String objet);

    /** Ajoute l'entrée et avance la tête de chaîne du tenant. */
    void ajouter(EntreeJournalConfiguration entree);
}
