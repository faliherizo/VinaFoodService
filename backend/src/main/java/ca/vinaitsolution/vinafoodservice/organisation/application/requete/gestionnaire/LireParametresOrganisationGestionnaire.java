package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireParametresOrganisationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.ParametresOrganisationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Paramètres du tenant et catalogues proposés au choix (référentiel borné : les catalogues du tenant, ≤ 200). */
public class LireParametresOrganisationGestionnaire {

    private final ParametresOrganisationRepository parametres;
    private final CataloguesReferentiel catalogues;

    public LireParametresOrganisationGestionnaire(ParametresOrganisationRepository parametres,
                                                  CataloguesReferentiel catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @ReferentielBorne
    public ParametresOrganisationVue traiter(LireParametresOrganisationRequete requete) {
        ParametresOrganisation courants = parametres.charger(requete.locataire());
        Optional<CatalogueTypesId> site = courants.catalogue(UsageCatalogue.TYPES_SITE);
        Optional<CatalogueTypesId> lieux = courants.catalogue(UsageCatalogue.TYPES_LIEU);
        List<CatalogueDisponibleVue> proposes = catalogues.catalogues(requete.locataire());
        List<CatalogueDisponibleVue> choix = avecLeDesigne(requete.locataire(), lieux, avecLeDesigne(requete.locataire(), site, proposes));
        return new ParametresOrganisationVue(site.map(CatalogueTypesId::valeur), lieux.map(CatalogueTypesId::valeur), choix);
    }

    /** Un catalogue désigné figure toujours parmi les choix, même au-delà de la borne de la liste. */
    private List<CatalogueDisponibleVue> avecLeDesigne(LocataireId locataire, Optional<CatalogueTypesId> designe,
                                                      List<CatalogueDisponibleVue> proposes) {
        Optional<CatalogueDisponibleVue> absent = designe
                .filter(id -> proposes.stream().noneMatch(catalogue -> catalogue.id().equals(id.valeur())))
                .flatMap(id -> catalogues.catalogue(locataire, id));
        return absent.map(catalogue -> Stream.concat(proposes.stream(), Stream.of(catalogue)).toList()).orElse(proposes);
    }
}
