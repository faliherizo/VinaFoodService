package ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ReferencesCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/**
 * Socle des commandes qui modifient une denrée existante (ADR 0040) : la denrée se charge dans la portée de l'utilisateur (403
 * hors portée, 404 inconnue ou d'un autre tenant), la modification est préparée sur la version lue, l'enregistrement est
 * conditionnel et la nouvelle version est rendue.
 */
public abstract class EditionDenreeGestionnaire {

    private final Services services;

    /** Dépôt des denrées, catalogues désignés, portée de l'utilisateur et horloge. */
    public record Services(DenreeRepository denrees, ReferencesCatalogue references, PorteeCatalogue portee, Horloge horloge) {
    }

    protected EditionDenreeGestionnaire(Services services) {
        this.services = services;
    }

    protected final Services services() {
        return services;
    }

    /**
     * @throws CatalogueHorsPortee si la permission d'écrire ne vaut sur aucun site
     * @throws DenreeIntrouvable   si la denrée est inconnue ou d'un autre tenant
     */
    protected final Denree charger(LocataireId locataire, DenreeId denree) {
        if (!services.portee().estOuverte(PermissionCatalogue.ECRIRE)) {
            throw new CatalogueHorsPortee();
        }
        return services.denrees().charger(locataire, denree).orElseThrow(DenreeIntrouvable::new);
    }

    protected final Modification modification(VersionAgregat versionLue, Acteur auteur) {
        return new Modification(versionLue, auteur, services.horloge().maintenant());
    }

    protected final VersionAgregat enregistrer(Denree modifiee, VersionAgregat versionLue) {
        services.denrees().mettreAJour(modifiee, versionLue);
        return modifiee.revision().version();
    }
}
