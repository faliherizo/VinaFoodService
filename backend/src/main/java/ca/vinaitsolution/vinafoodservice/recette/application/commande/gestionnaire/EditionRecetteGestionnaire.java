package ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteHorsPortee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/**
 * Socle des commandes qui modifient une recette existante (ADR 0040) : la portée de la permission est vérifiée (403), la recette
 * se charge dans le tenant (404), la modification est préparée sur la version lue, l'enregistrement est conditionnel et la
 * nouvelle version d'agrégat est rendue.
 */
public abstract class EditionRecetteGestionnaire {

    private final Services services;

    /** Dépôt des recettes, portée de l'utilisateur et horloge. */
    public record Services(RecetteRepository recettes, PorteeRecette portee, Horloge horloge) {
    }

    protected EditionRecetteGestionnaire(Services services) {
        this.services = services;
    }

    protected final Services services() {
        return services;
    }

    /** @throws RecetteHorsPortee si la permission ne vaut pas dans la portée requise */
    protected final void exigerPortee(PermissionRecette permission) {
        if (!services.portee().estOuverte(permission)) {
            throw new RecetteHorsPortee();
        }
    }

    /**
     * @throws RecetteHorsPortee  hors portée
     * @throws RecetteIntrouvable si la recette est inconnue ou d'un autre tenant
     */
    protected final Recette charger(PermissionRecette permission, LocataireId locataire, RecetteId recette) {
        exigerPortee(permission);
        return services.recettes().charger(locataire, recette).orElseThrow(RecetteIntrouvable::new);
    }

    protected final Modification modification(VersionAgregat versionLue, Acteur auteur) {
        return new Modification(versionLue, auteur, services.horloge().maintenant());
    }

    protected final VersionAgregat enregistrer(Recette modifiee, VersionAgregat versionLue) {
        services.recettes().mettreAJour(modifiee, versionLue);
        return modifiee.revision().version();
    }
}
