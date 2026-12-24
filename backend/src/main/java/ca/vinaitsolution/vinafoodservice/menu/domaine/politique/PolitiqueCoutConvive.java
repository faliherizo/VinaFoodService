package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;

/**
 * Coût par convive d'un repas selon ses choix (ADR 0121, 0204) : une stratégie du logiciel que le tenant choisit, dont le code est
 * publié avec le coût, ainsi que la part de chaque choix et son origine. Un choix sans coût n'est jamais compté à 0 $ sans rendre le
 * montant partiel.
 */
public interface PolitiqueCoutConvive {

    String code();

    /** Vrai si la stratégie pondère par la popularité observée : le lecteur ne la lit que dans ce cas. */
    boolean litPopularite();

    CoutConvive coutParConvive(RepasAChiffrer repas);
}
