package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;

import java.util.List;

/** Couche anticorruption vers les présences prévues publiées par la prévision (VF-16), repas par repas. */
public interface PresencesFinance {

    List<CalculPrevisionnel.RepasPrevu> presences(LocataireId locataire, SiteId site, SemaineIso semaine);
}
