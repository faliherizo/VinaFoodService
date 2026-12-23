package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

/**
 * Fournisseurs des contrats non échus au jour qui desservent chacun des sites (couche anticorruption vers tarification), lus en une
 * fois pour tous les sites (VF-81, ADR 0163) ; sans leur nom, que le port publié des coûts n'expose pas. Un site qu'aucun contrat ne
 * dessert est absent.
 */
public interface FournisseursDesSites {

    @LectureComposeeBornee(borne = "≤ 200 sites (CoutsHistoriques.SITES_MAX) ; une requête")
    Map<SiteId, Set<FournisseurId>> fournisseurs(LocataireId locataire, Set<SiteId> sites, LocalDate jour);
}
