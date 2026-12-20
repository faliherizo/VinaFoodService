package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Devise de tenue du tenant (VF-52), celle des montants des budgets ; couche anticorruption vers la finance. */
public interface DevisePilotage {

    String devise(LocataireId locataire);
}
