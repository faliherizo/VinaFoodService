package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Fournisseurs vus de l'approvisionnement (couche anticorruption vers la tarification et l'organisation). */
public interface FournisseursApprovisionnement {

    /** Fournisseurs des contrats non échus au jour qui desservent le site, triés par nom ; vide si aucun. */
    @ReferentielBorne
    List<FournisseurVue> desservant(LocataireId locataire, SiteId site, LocalDate jour);

    /** Le fournisseur du tenant ; vide s'il est inconnu ou n'est pas un fournisseur. */
    Optional<FournisseurVue> fournisseur(LocataireId locataire, FournisseurId fournisseur);
}
