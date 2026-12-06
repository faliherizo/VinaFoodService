package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;

import java.util.List;
import java.util.Optional;

/**
 * Coût par convive d'un repas selon ses choix (ADR 0121) : une stratégie sélectionnable par la configuration, dont le code est
 * publié avec le coût. Un choix sans coût (absent) n'est jamais compté à 0 $ sans rendre le montant partiel.
 */
public interface PolitiqueCoutConvive {

    String code();

    MontantPrevu coutParConvive(List<Optional<CoutMets>> choix);
}
