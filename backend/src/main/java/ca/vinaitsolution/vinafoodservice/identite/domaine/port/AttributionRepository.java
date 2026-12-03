package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;

import java.util.Optional;

public interface AttributionRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionDejaExistante si le même rôle est déjà attribué avec la même portée */
    void ajouter(Attribution attribution);

    void retirer(Attribution attribution);

    Optional<Attribution> charger(LocataireId locataire, AttributionId id);
}
