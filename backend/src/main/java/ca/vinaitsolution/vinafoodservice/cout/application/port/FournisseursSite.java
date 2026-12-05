package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.FournisseurSiteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/** Fournisseurs des contrats non échus au jour qui desservent le site (couche anticorruption vers tarification et organisation). */
public interface FournisseursSite {

    /** Triés par nom puis identifiant ; vide si aucun contrat ne dessert le site. */
    @ReferentielBorne
    List<FournisseurSiteVue> fournisseurs(LocataireId locataire, SiteId site, LocalDate jour);
}
