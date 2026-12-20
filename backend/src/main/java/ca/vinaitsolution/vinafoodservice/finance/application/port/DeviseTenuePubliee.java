package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/**
 * Port publié par la finance (VF-52, ADR 0172) : devise de tenue du tenant (code ISO 4217), celle de tous les montants publiés des
 * budgets ; le dollar canadien si les paramètres financiers n'ont jamais été enregistrés.
 */
public interface DeviseTenuePubliee {

    String devise(LocataireId locataire);
}
