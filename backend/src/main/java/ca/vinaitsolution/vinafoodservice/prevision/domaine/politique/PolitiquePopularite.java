package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;

/**
 * Stratégie d'estimation de la popularité relative des choix d'un repas (EF-23, ADR 0104, 0126) : déterministe, elle publie ses
 * facteurs. Une nouvelle stratégie s'ajoute par une implémentation, jamais par une condition dans le code appelant.
 */
public interface PolitiquePopularite {

    CodeStrategiePopularite code();

    EstimationPopularite estimer(ContextePopularite contexte);
}
