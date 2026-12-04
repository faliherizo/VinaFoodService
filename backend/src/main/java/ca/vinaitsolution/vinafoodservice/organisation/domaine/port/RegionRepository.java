package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;

/** Régions du tenant. */
public interface RegionRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans le tenant */
    void ajouter(Region region);

    /** Faux pour une région inconnue ou d'un autre tenant. */
    boolean existe(LocataireId locataire, RegionId region);
}
