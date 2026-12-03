package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des désignations de catalogues : une par (tenant, rôle). */
public final class DesignationsMemoire implements DesignationCatalogueRepository {

    private final Map<String, DesignationCatalogue> designations = new HashMap<>();

    @Override
    public Optional<DesignationCatalogue> charger(LocataireId locataire, RoleCatalogue role) {
        return Optional.ofNullable(designations.get(cle(locataire, role)));
    }

    @Override
    public void enregistrer(DesignationCatalogue designation) {
        designations.put(cle(designation.locataire(), designation.role()), designation);
    }

    @Override
    public void retirer(LocataireId locataire, RoleCatalogue role) {
        designations.remove(cle(locataire, role));
    }

    private static String cle(LocataireId locataire, RoleCatalogue role) {
        return locataire.valeur() + "/" + role.valeur();
    }
}
