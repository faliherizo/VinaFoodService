package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Compteur des numéros de commande du tenant, par année : chaque appel réserve le rang suivant, même sous appels simultanés. */
public interface NumerosCommandeRepository {

    int prochain(LocataireId locataire, int annee);
}
