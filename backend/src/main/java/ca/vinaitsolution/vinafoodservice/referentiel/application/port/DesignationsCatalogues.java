package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Port publié aux autres modules : catalogue que le tenant a désigné pour ce rôle (ex. {@code recette.allergene}) ; vide si aucun. */
public interface DesignationsCatalogues {

    Optional<UUID> designe(LocataireId locataire, String role);
}
