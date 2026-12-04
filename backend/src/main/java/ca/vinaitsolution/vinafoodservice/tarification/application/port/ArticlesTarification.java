package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.Map;
import java.util.Set;

/** Articles des fournisseurs vus de la tarification (couche anticorruption vers le catalogue, VF-02). */
public interface ArticlesTarification {

    /** Articles actifs du fournisseur, d'une denrée active, indexés par code produit ; un code inconnu est absent. */
    Map<String, ArticleRetenu> actifsParCode(LocataireId locataire, FournisseurId fournisseur, Set<String> codes);
}
