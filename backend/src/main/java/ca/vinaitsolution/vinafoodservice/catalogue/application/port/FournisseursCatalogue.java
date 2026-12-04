package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/**
 * Fournisseurs du tenant vus depuis le catalogue (couche anticorruption vers organisation) : organisations partenaires de nature
 * fournisseur, triées par code (ADR 0101).
 */
public interface FournisseursCatalogue {

    @ReferentielBorne
    List<FournisseurVue> fournisseurs(LocataireId locataire);
}
