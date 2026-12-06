package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Réglage du connecteur financier du tenant sur la version lue (VF-27), tel que saisi : le domaine juge chaque valeur. */
public record ReglerConnecteurComptableCommande(LocataireId locataire, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Stratégie, adresses de l'API et du point de jeton, nom du secret, échanges assurés, cadences (heures) et activation. */
    public record Saisie(Optional<String> protocole, Optional<String> adresse, Optional<String> jeton, Optional<String> secret,
                         List<String> capacites, Cadences cadences, boolean actif) {

        public Saisie {
            capacites = List.copyOf(capacites);
            Objects.requireNonNull(cadences, "cadences");
        }
    }

    /** Cadences saisies, en heures. */
    public record Cadences(Optional<Integer> budgetsHeures, Optional<Integer> facturesHeures) {
    }

    public ReglerConnecteurComptableCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
