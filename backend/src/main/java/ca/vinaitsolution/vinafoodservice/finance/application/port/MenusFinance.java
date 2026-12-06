package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;

import java.util.List;

/** Couche anticorruption vers les menus approuvés publiés par le menu (VF-08) : recettes offertes à chaque repas. */
public interface MenusFinance {

    List<CalculPrevisionnel.MenuServi> menus(LocataireId locataire, SiteId site, SemaineIso semaine);
}
