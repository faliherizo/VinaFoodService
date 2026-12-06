package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;

/**
 * Stratégie de recommandation offerte par le logiciel (ADR 0104, 0143) : déterministe, bornée, et chaque proposition publie ses
 * facteurs. Elle dit ce qu'elle lit : l'application ne lit que cela. Une nouvelle stratégie s'ajoute par une implémentation inscrite
 * au registre, sans toucher les gestionnaires.
 */
public interface PolitiqueRecommandation {

    /** Facteur publié quand les règles de composition actives admettent le changement proposé. */
    Facteur REGLES_RESPECTEES = new Facteur("reglesRespectees", "true");

    CodeRecommandation code();

    /** La stratégie lit-elle les surplus du site (EF-48) ? */
    default boolean exigeSurplus() {
        return false;
    }

    /** La stratégie lit-elle les portions servies au site (EF-26) ? */
    default boolean exigeHistorique() {
        return false;
    }

    /** La stratégie lit-elle des mets candidats du bottin, par type de plat, avec leurs denrées (EF-49) ? */
    default boolean exigeCandidatsDuBottin() {
        return false;
    }

    Recommandations recommander(ContexteRecommandation contexte);
}
