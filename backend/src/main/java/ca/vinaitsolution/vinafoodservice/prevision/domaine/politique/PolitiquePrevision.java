package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;

/**
 * Stratégie de prévision de la fréquentation d'un repas (ADR 0104) : déterministe, elle publie les facteurs de son calcul. Une
 * nouvelle stratégie s'ajoute par une nouvelle implémentation, jamais par une condition dans le code appelant.
 */
public interface PolitiquePrevision {

    CodeStrategie code();

    Recommandation prevoir(ContextePrevision contexte);
}
