package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Remplacement du profil OData du connecteur comptable sur la version lue (VF-47), tel que saisi : le domaine juge chaque nom. */
public record RemplacerProfilODataCommande(LocataireId locataire, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Noms distants par collection et par champ logique (clés : leurs codes), champ du filtre incrémental, envoi du secret. */
    public record Saisie(Map<String, String> collections, Map<String, String> champs, Optional<String> filtreIncremental,
                         Optional<String> envoiSecret) {

        public Saisie {
            collections = collections == null ? Map.of() : Map.copyOf(collections);
            champs = champs == null ? Map.of() : Map.copyOf(champs);
            Objects.requireNonNull(filtreIncremental, "filtreIncremental");
            Objects.requireNonNull(envoiSecret, "envoiSecret");
        }
    }

    public RemplacerProfilODataCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
