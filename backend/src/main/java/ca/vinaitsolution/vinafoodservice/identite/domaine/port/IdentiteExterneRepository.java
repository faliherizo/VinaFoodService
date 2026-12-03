package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;

import java.util.Optional;

public interface IdentiteExterneRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteDejaRattachee si l'identité a déjà un compte dans le tenant */
    void ajouter(IdentiteExterne identite);

    void retirer(IdentiteExterne identite);

    Optional<IdentiteExterne> charger(LocataireId locataire, IdentiteExterneId id);

    Optional<IdentiteExterne> parReference(LocataireId locataire, ReferenceExterne reference);
}
