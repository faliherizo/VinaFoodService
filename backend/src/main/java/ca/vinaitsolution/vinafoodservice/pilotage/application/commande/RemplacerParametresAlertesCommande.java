package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Remplacement des paramètres des alertes du tenant sur la version lue (ADR 0040), tels que saisis. */
public record RemplacerParametresAlertesCommande(LocataireId locataire, VersionAgregat versionLue, Saisie saisie, Acteur auteur) {

    /** Réglages par type et niveaux critiques saisis. */
    public record Saisie(List<ReglageSaisi> reglages, List<NiveauSaisi> niveaux) {

        public Saisie {
            reglages = List.copyOf(reglages);
            niveaux = List.copyOf(niveaux);
        }
    }

    /** Type, activation et seuil saisis (absents : refusés sur le champ). */
    public record ReglageSaisi(Optional<String> type, Optional<Boolean> actif, Optional<Integer> seuil) {

        public ReglageSaisi {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(actif, "actif");
            Objects.requireNonNull(seuil, "seuil");
        }
    }

    /** Denrée, site facultatif et quantité saisis. */
    public record NiveauSaisi(Optional<UUID> denree, Optional<UUID> site, Optional<BigDecimal> quantite) {

        public NiveauSaisi {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(quantite, "quantite");
        }
    }

    public RemplacerParametresAlertesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
