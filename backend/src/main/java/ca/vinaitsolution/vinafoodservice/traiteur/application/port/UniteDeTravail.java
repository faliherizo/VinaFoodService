package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

/**
 * Unité de travail du service de traiteur : l'écriture d'une demande et ce que préparent les abonnés de ses événements (boîte d'envoi,
 * sortie d'inventaire) réussissent ou échouent ensemble (ADR 0171).
 */
public interface UniteDeTravail {

    void executer(Runnable travail);
}
