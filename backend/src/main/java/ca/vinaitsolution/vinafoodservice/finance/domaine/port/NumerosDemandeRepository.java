package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;

/** Compteur annuel des numéros de demande du tenant, par nature : deux préparations simultanées n'obtiennent jamais le même rang. */
public interface NumerosDemandeRepository {

    int prochain(LocataireId locataire, NatureAjustement nature, int annee);
}
