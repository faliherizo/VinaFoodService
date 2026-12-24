package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Devise des montants du coût de revient (VF-88) : la devise de tenue du tenant (code ISO 4217, ADR 0172), celle des prix convenus et
 * chargés — anticorruption vers la finance.
 */
public interface DeviseCout {

    String devise(LocataireId locataire);
}
