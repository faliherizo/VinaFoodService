package ca.vinaitsolution.vinafoodservice.organisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.OrganisationPartenaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;

import java.util.Optional;

/** Organisations partenaires du tenant. */
public interface PartenaireRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans le tenant */
    void ajouter(OrganisationPartenaire partenaire);

    /** Vide pour un partenaire inconnu ou d'un autre tenant. */
    Optional<OrganisationPartenaire> charger(LocataireId locataire, PartenaireId partenaire);
}
