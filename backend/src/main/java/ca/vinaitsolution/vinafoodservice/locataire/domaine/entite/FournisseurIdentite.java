package ca.vinaitsolution.vinafoodservice.locataire.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.AdressesFournisseur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ClientOidc;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.RevendicationSujet;

import java.util.Objects;

/** Fournisseur d'identité d'un tenant (MT-12 a, règle 1) : un seul par tenant, remplacé d'un bloc. */
public record FournisseurIdentite(LocataireId locataire, AdressesFournisseur adresses, ClientOidc client, Reglage reglage) {

    public FournisseurIdentite {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(adresses, "adresses");
        Objects.requireNonNull(client, "client");
        Objects.requireNonNull(reglage, "reglage");
    }

    /**
     * Revendication du sujet, état, et présence dans la liste publique de la page Connexion (MT-12 b, règle 7) : masquée par défaut,
     * l'organisation reste joignable par son lien direct.
     */
    public record Reglage(RevendicationSujet revendication, boolean estActif, boolean estVisibleAuChoix) {

        public Reglage {
            Objects.requireNonNull(revendication, "revendication");
        }
    }
}
