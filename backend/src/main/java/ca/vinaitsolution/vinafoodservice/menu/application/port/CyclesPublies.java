package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CyclesSitePubliesVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-25, tableaux de bord) : par site, le nombre de cycles de menus soumis à la validation (ADR 0120)
 * et qui attendent une décision. Un site sans cycle soumis est absent. Aucune portée d'utilisateur n'est appliquée : le lecteur
 * vérifie la sienne.
 */
public interface CyclesPublies {

    /** Au plus {@value #SITES_MAX} sites par lecture. */
    int SITES_MAX = 200;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites (jamais une liste tronquée) */
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    List<CyclesSitePubliesVue> enValidation(LocataireId locataire, Set<UUID> sites);
}
