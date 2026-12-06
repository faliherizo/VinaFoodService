package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuPublieVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié aux autres modules (VF-09, besoins de l'approvisionnement) : les menus <strong>approuvés</strong> servis à un site,
 * date par date. Pour chaque date, le cycle approuvé du site commencé le plus récemment, au plus tard ce jour-là, la sert (un cycle
 * recommence après son dernier jour) ; une date qu'aucun cycle approuvé ne sert est absente. Un site inconnu ou mal formé : liste
 * vide. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne ; il borne la période (au plus 62 jours).
 */
public interface MenusPublies {

    List<MenuPublieVue> menusApprouves(LocataireId locataire, String site, LocalDate du, LocalDate au);
}
