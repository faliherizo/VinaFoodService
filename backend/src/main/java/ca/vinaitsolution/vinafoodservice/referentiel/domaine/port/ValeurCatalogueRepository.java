package ca.vinaitsolution.vinafoodservice.referentiel.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;

import java.util.Optional;

public interface ValeurCatalogueRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise si le code est pris dans le catalogue */
    void ajouter(ValeurCatalogue valeur);

    void mettreAJour(ValeurCatalogue valeur);

    Optional<ValeurCatalogue> charger(LocataireId locataire, ValeurCatalogueId id);
}
