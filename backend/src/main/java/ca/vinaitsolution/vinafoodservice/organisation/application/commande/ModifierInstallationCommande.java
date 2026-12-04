package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Nouveau réglage d'un site (VF-01d) préparé sur la version lue : remplacement complet du nom, du fuseau, de la région et de
 * la capacité (une région ou une capacité absente est retirée). {@code versionLue} vient de {@code If-Match}.
 */
public record ModifierInstallationCommande(LocataireId locataire, InstallationId installation, VersionAgregat versionLue,
                                           String nom, Reglage reglage, Acteur auteur) {

    public ModifierInstallationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(auteur, "auteur");
    }

    /** Implantation telle que reçue, validée par le gestionnaire. */
    public record Reglage(Optional<String> fuseau, Optional<UUID> regionId, OptionalInt capacite) {
    }
}
