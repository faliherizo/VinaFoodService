package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Compteur annuel des numéros de transfert du tenant : deux envois simultanés n'obtiennent jamais le même rang. */
public interface NumerosTransfertRepository {

    int prochain(LocataireId locataire, int annee);
}
