package ca.vinaitsolution.vinafoodservice.recette.application.port;

/**
 * Action différée à la validation de la transaction en cours : un effet hors de la base (le retrait d'un binaire) n'a lieu que si
 * l'écriture en base, journal de configuration compris, est validée. Hors transaction, l'action s'exécute aussitôt.
 */
public interface ApresValidation {

    void executer(Runnable action);
}
