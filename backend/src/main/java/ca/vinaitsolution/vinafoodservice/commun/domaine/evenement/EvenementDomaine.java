package ca.vinaitsolution.vinafoodservice.commun.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Fait métier publié par un module ; il porte toujours son tenant (aucun traitement sans tenant, MT-CA-4). */
public interface EvenementDomaine {

    LocataireId locataire();
}
