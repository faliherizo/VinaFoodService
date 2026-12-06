package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Stratégie de composition offerte par le logiciel (ADR 0119) : son code, les paramètres qu'elle exige, et l'évaluation d'un cycle
 * en violations situées et expliquées (ADR 0104). Le tenant l'instancie en règles ; une nouvelle stratégie s'ajoute par une
 * implémentation, sans toucher les gestionnaires.
 */
public interface PolitiqueComposition {

    CodeStrategie code();

    Set<Parametre> parametresExiges();

    /** Paramètres lus : ceux exigés et les types de repas visés (vides : tous). */
    default Set<Parametre> parametresAdmis() {
        Set<Parametre> admis = EnumSet.of(Parametre.TYPES_REPAS);
        admis.addAll(parametresExiges());
        return Set.copyOf(admis);
    }

    /** Bornes du seuil, pour une stratégie qui en exige un. */
    default Optional<BornesSeuil> bornesSeuil() {
        return Optional.empty();
    }

    /** La stratégie lit-elle l'intervalle du coût des mets ? Sinon, le contrôle ne chiffre rien. */
    default boolean exigeCouts() {
        return false;
    }

    /**
     * La stratégie lit-elle la popularité prévue des mets (VF-17) ? Sinon, le contrôle ne la demande pas à la prévision.
     */
    default boolean exigePopularites() {
        return false;
    }

    /** Violations du cycle ; un mets absent de {@code mets} est inconnu (ni type, ni famille, ni intervalle). */
    List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres);

    /**
     * Violations du cycle, la popularité prévue des repas connue (VF-17) ; une stratégie qui ne la lit pas l'ignore.
     */
    default List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres,
                                    PopularitesCycle popularites) {
        return evaluer(menus, mets, parametres);
    }

    /**
     * Facteurs qui valent pour toute la règle, violée ou non (ADR 0104) : ce que la stratégie n'a pas pu juger, par exemple. Aucun
     * par défaut.
     */
    default List<Facteur> facteurs(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        return List.of();
    }

    /** Facteurs de la règle, la popularité prévue des repas connue (VF-17) ; une stratégie qui ne la lit pas l'ignore. */
    default List<Facteur> facteurs(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres,
                                   PopularitesCycle popularites) {
        return facteurs(menus, mets, parametres);
    }

    /** Repas composés des types de repas visés, dans l'ordre du cycle. */
    static SortedMap<RepasDuCycle, List<RecetteId>> repasVises(MenusCycle menus, ParametresRegle parametres) {
        SortedMap<RepasDuCycle, List<RecetteId>> vises = new TreeMap<>();
        menus.repas().forEach((repas, choix) -> {
            if (parametres.vise(repas.typeRepas())) {
                vises.put(repas, choix);
            }
        });
        return vises;
    }

    /** Caractéristiques connues d'un mets ; inconnu sinon. */
    static CaracteristiquesMets de(Map<RecetteId, CaracteristiquesMets> mets, RecetteId recette) {
        return mets.getOrDefault(recette, CaracteristiquesMets.INCONNU);
    }
}
