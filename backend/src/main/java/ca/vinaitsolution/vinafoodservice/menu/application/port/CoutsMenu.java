package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Coûts des mets au site et à la date des prix, vus du menu (couche anticorruption vers le coût de revient, ADR 0121). Aucune
 * portée n'est appliquée : le lecteur exige {@link #PERMISSION_COUTS} sur le site avant d'exposer un montant.
 */
public interface CoutsMenu {

    /** Permission de lecture des coûts (module coût). */
    String PERMISSION_COUTS = "cout.lire";

    /** Au plus 500 mets ; un mets sans version active est absent du résultat. */
    Map<RecetteId, CoutMetsVue> couts(LocataireId locataire, SiteId site, LocalDate jour, Set<RecetteId> recettes);
}
