package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;

/**
 * Publie un événement de domaine vers les modules abonnés, de façon synchrone : si un abonné échoue, l'opération qui publie
 * échoue aussi (c'est ce qui garantit qu'un démasquage n'est jamais rendu sans avoir été consigné).
 */
public interface PublicateurEvenements {

    void publier(EvenementDomaine evenement);
}
