package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Locataire;

import java.util.Optional;

public interface LocataireRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeLocataireDejaUtilise si le code est déjà inscrit */
    void ajouter(Locataire locataire);

    void mettreAJour(Locataire locataire);

    Optional<Locataire> charger(LocataireId id);
}
