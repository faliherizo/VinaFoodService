package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;

import java.util.List;

/** Fournisseurs et sites du tenant vus de la tarification (couche anticorruption vers organisation), triés par code. */
public interface ReferencesTarification {

    /** Organisations partenaires de nature fournisseur. */
    @ReferentielBorne
    List<ReferenceVue> fournisseurs(LocataireId locataire);

    @ReferentielBorne
    List<ReferenceVue> sites(LocataireId locataire);
}
