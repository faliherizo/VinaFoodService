package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Remplace toutes les cibles de l'abonnement de la personne authentifiée (VF-50) ; aucune : elle se désabonne. */
public record RemplacerMesAbonnementsCommande(LocataireId locataire, Acteur auteur, List<CibleSaisie> cibles) {

    public RemplacerMesAbonnementsCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(auteur, "auteur");
        cibles = List.copyOf(cibles);
    }

    /** Cible saisie d'un abonnement, de la personne ou d'un rôle : site facultatif (tous les sites) et type, à valider. */
    public record CibleSaisie(Optional<UUID> site, Optional<String> type) {

        public CibleSaisie {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(type, "type");
        }
    }
}
