package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerMesAbonnementsCommande.CibleSaisie;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Remplace toutes les cibles de l'abonnement d'un rôle du tenant (VF-50), consigné au journal de configuration. */
public record RemplacerAbonnementsRoleCommande(LocataireId locataire, UUID role, List<CibleSaisie> cibles, Acteur auteur) {

    public RemplacerAbonnementsRoleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(role, "role");
        cibles = List.copyOf(cibles);
        Objects.requireNonNull(auteur, "auteur");
    }
}
