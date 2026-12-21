package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot.ParametresOrganisationDepot;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.ParametresOrganisationJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Une ligne par tenant, créée à la première désignation (insertion ou remplacement en une instruction). */
@Repository
public class ParametresOrganisationRepositoryAdaptateur implements ParametresOrganisationRepository {

    private final ParametresOrganisationDepot depot;
    private final PorteeLocataire portee;

    public ParametresOrganisationRepositoryAdaptateur(ParametresOrganisationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresOrganisation charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(jpa -> new ParametresOrganisation(locataire, designes(jpa)))
                .orElseGet(() -> ParametresOrganisation.initiaux(locataire));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresOrganisation parametres) {
        portee.appliquer(parametres.locataire());
        depot.enregistrer(parametres.locataire().valeur(), designe(parametres, UsageCatalogue.TYPES_SITE),
                designe(parametres, UsageCatalogue.TYPES_LIEU));
    }

    private static Map<UsageCatalogue, CatalogueTypesId> designes(ParametresOrganisationJpa jpa) {
        Map<UsageCatalogue, CatalogueTypesId> designes = new EnumMap<>(UsageCatalogue.class);
        Optional.ofNullable(jpa.catalogueTypesSiteId()).ifPresent(id -> designes.put(UsageCatalogue.TYPES_SITE, new CatalogueTypesId(id)));
        Optional.ofNullable(jpa.catalogueTypesLieuId()).ifPresent(id -> designes.put(UsageCatalogue.TYPES_LIEU, new CatalogueTypesId(id)));
        return designes;
    }

    private static UUID designe(ParametresOrganisation parametres, UsageCatalogue usage) {
        return parametres.catalogue(usage).map(CatalogueTypesId::valeur).orElse(null);
    }
}
