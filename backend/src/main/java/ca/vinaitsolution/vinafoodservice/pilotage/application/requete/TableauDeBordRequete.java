package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Tableau de bord demandé (EF-60) par une personne (sa composition est celle du profil de ses rôles, VF-52) : profil d'horizon (le
 * premier offert s'il est absent) et site facultatif (terrain : le premier lisible).
 */
public record TableauDeBordRequete(LocataireId locataire, Acteur acteur, Optional<String> profil, Optional<UUID> site) {

    public TableauDeBordRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(profil, "profil");
        Objects.requireNonNull(site, "site");
    }
}
