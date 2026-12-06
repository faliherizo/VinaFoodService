package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Couche anticorruption vers les coûts de revient publiés (VF-08) : coût par portion de chaque recette au lundi de la semaine. */
public interface CoutsRecettesFinance {

    /** Les recettes sans version active sont absentes ; demandées par lots de 500 au plus. */
    Map<UUID, CalculPrevisionnel.CoutRecette> couts(LocataireId locataire, SiteId site, SemaineIso semaine, Set<UUID> recettes);
}
