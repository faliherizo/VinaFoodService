package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Couche anticorruption vers le catalogue ({@code RepertoireDenrees}) et les recettes ({@code CompositionsRecettes}) : ce qu'un
 * transfert peut déplacer. Un identifiant inconnu ou d'un autre tenant est absent.
 */
public interface ObjetsFinance {

    /** Denrées (au plus 100), retirées comprises, avec leur unité principale. */
    Map<UUID, ObjetFinanceVue> denrees(LocataireId locataire, Set<UUID> denrees);

    /** Mets actifs (au plus 100). */
    Map<UUID, ObjetFinanceVue> mets(LocataireId locataire, Set<UUID> recettes);

    /** Denrées actives dont le nom ou le code contient le texte (au plus 20). */
    @ReferentielBorne
    List<ObjetFinanceVue> rechercherDenrees(LocataireId locataire, String texte);

    /** Mets actifs, par nom. */
    Page<ObjetFinanceVue> metsActifs(LocataireId locataire, Pagination pagination);
}
