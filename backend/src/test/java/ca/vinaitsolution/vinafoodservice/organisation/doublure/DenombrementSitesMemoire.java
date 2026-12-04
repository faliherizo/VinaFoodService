package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;

import java.time.LocalDate;

/** Doublure du port publié {@link DenombrementSites}, sur les sites de la doublure du dépôt. */
public final class DenombrementSitesMemoire implements DenombrementSites {

    private final InstallationRepositoryMemoire installations;

    public DenombrementSitesMemoire(InstallationRepositoryMemoire installations) {
        this.installations = installations;
    }

    @Override
    public long actifsLe(LocataireId locataire, LocalDate jour) {
        return installations.installations().stream().filter(site -> site.locataire().equals(locataire))
                .filter(site -> site.periode().estActiveLe(jour)).count();
    }
}
