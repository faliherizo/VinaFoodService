package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Nouveau site. Sans date de début, il est actif dès aujourd'hui ; sans fuseau, il prend le fuseau par défaut de la plateforme ;
 * type, région et capacité sont facultatifs. L'auteur signe la première révision du site (ADR 0040).
 */
public record CreerInstallationCommande(LocataireId locataire, String code, String nom, Optional<LocalDate> activeDu,
                                        Optional<TypeInstallationId> type, Implantation implantation, Acteur auteur) {

    /** Éléments d'implantation tels que reçus, validés par le gestionnaire. */
    public record Implantation(Optional<UUID> regionId, Optional<String> fuseau, OptionalInt capacite) {

        public static Implantation aucune() {
            return new Implantation(Optional.empty(), Optional.empty(), OptionalInt.empty());
        }
    }
}
