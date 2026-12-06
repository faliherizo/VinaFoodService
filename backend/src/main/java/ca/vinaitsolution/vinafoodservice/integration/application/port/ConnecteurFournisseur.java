package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

/**
 * Stratégie d'échange avec un fournisseur (ADR 0157) : une implémentation par protocole (API REST JSON générique documentée, doublure de
 * démonstration…), choisie par le tenant pour chaque connecteur ; un nouveau protocole s'ajoute par une nouvelle implémentation.
 * <p>
 * Contrat commun (suites de contrat) : aucun appel n'est fait dans une transaction ; le secret est lu au coffre par l'implémentation et ne
 * remonte jamais ; tout échec lève {@link EchangeEchoue} avec un code stable, jamais le message du fournisseur ; l'envoi d'un bon
 * transmet son numéro de commande comme clé d'idempotence, de sorte qu'un second envoi ne crée pas un second bon chez le fournisseur.
 */
public interface ConnecteurFournisseur {

    CodeProtocole protocole();

    /** La stratégie appelle-t-elle le réseau (et exige-t-elle une adresse autorisée) ? */
    boolean exigeAdresse();

    /** @throws EchangeEchoue si la liste ne peut être tirée ou est illisible */
    ListePrixTireeVue tirerPrix(Connecteur connecteur);

    /** @throws EchangeEchoue si le fournisseur n'accuse pas réception du bon */
    void envoyerBon(Connecteur connecteur, EnvoiBon envoi);

    /** Essai de connexion et d'authentification, sans effet chez le fournisseur. @throws EchangeEchoue en cas d'échec */
    void tester(Connecteur connecteur);
}
