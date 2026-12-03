package ca.vinaitsolution.vinafoodservice.locataire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;

import java.util.Optional;

/** Modules désactivés d'un tenant, portés par le registre des tenants (ADR 0019) ; vide si le tenant n'est pas inscrit. */
public interface ModulesLocataireRepository {

    Optional<ModulesLocataire> charger(LocataireId locataire);

    void enregistrer(ModulesLocataire modules);
}
