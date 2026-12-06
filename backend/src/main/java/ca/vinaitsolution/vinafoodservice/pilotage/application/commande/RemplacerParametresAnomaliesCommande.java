package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Remplacement des paramètres de la détection d'anomalies du tenant sur la version lue (ADR 0040), tels que saisis. */
public record RemplacerParametresAnomaliesCommande(LocataireId locataire, VersionAgregat versionLue, List<ReglageSaisi> reglages,
                                                   Acteur auteur) {

    /** Type, activation, seuil et fenêtre saisis (absents : refusés sur le champ). */
    public record ReglageSaisi(Optional<String> type, Optional<Boolean> actif, Optional<Integer> seuil, Optional<Integer> fenetre) {

        public ReglageSaisi {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(actif, "actif");
            Objects.requireNonNull(seuil, "seuil");
            Objects.requireNonNull(fenetre, "fenetre");
        }
    }

    public RemplacerParametresAnomaliesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        reglages = List.copyOf(reglages);
        Objects.requireNonNull(auteur, "auteur");
    }
}
