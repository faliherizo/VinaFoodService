package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContexteQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.QuantiteRecommandee;

/**
 * Stratégie de recommandation de la quantité d'un mets (EF-25, ADR 0104, 0138) : déterministe, elle publie ses facteurs. Une
 * nouvelle stratégie s'ajoute par une nouvelle implémentation enregistrée, jamais par une condition dans le code appelant.
 */
public interface PolitiqueQuantites {

    CodeStrategieQuantites code();

    QuantiteRecommandee recommander(ContexteQuantite contexte);
}
