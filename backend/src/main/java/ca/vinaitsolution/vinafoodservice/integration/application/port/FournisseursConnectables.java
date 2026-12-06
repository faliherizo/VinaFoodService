package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.util.List;
import java.util.Optional;

/** Fournisseurs du tenant (couche anticorruption vers les partenaires de l'organisation), triés par code. */
public interface FournisseursConnectables {

    @ReferentielBorne
    List<FournisseurConnectableVue> fournisseurs(LocataireId locataire);

    Optional<FournisseurConnectableVue> fournisseur(LocataireId locataire, FournisseurId fournisseur);
}
