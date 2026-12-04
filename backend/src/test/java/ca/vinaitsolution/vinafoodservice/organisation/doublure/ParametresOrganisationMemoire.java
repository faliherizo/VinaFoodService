package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Doublure des paramètres ; mêmes garanties que l'adaptateur JDBC (suite de contrat). */
public final class ParametresOrganisationMemoire implements ParametresOrganisationRepository {

    private final Map<LocataireId, ParametresOrganisation> parametres = new HashMap<>();

    @Override
    public ParametresOrganisation charger(LocataireId locataire) {
        ParametresOrganisation trouves = parametres.get(locataire);
        return trouves == null ? ParametresOrganisation.initiaux(locataire)
                : copie(trouves);
    }

    @Override
    public void enregistrer(ParametresOrganisation enregistres) {
        parametres.put(enregistres.locataire(), copie(enregistres));
    }

    private static ParametresOrganisation copie(ParametresOrganisation source) {
        Map<UsageCatalogue, CatalogueTypesId> designes = new EnumMap<>(UsageCatalogue.class);
        for (UsageCatalogue usage : UsageCatalogue.values()) {
            source.catalogue(usage).ifPresent(catalogue -> designes.put(usage, catalogue));
        }
        return new ParametresOrganisation(source.locataire(), designes);
    }
}
