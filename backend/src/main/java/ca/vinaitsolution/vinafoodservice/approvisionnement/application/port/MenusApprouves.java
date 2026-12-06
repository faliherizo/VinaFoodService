package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/**
 * Menus approuvés servis au site, jour par jour (couche anticorruption vers le module menu, VF-08) : pour chaque date, le cycle
 * approuvé en vigueur du site. Une date sans cycle approuvé est absente.
 */
public interface MenusApprouves {

    List<MenuDuJour> menus(LocataireId locataire, SiteId site, PeriodeBesoins periode);
}
