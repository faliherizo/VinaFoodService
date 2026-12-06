package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsChiffreVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Ingrédients par portion des mets, chiffrés au site et à la date des prix (couche anticorruption vers le port publié du coût de
 * revient {@code ChiffragesPublies}, VF-20, ADR 0152). Aucune portée n'est appliquée : le lecteur n'expose un montant qu'avec la
 * permission de lire les coûts du site. Un mets sans version active est absent.
 */
public interface ChiffragesMenu {

    @LectureComposeeBornee(borne = "au plus 500 mets (ceux de la période et les mets proposés)")
    Map<RecetteId, MetsChiffreVue> chiffrages(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes);
}
