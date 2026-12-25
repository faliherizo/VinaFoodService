package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonsDepassesVue;

import java.util.Objects;

/**
 * Retire les envois non accusés des bons dépassés d'une commande : bons remplacés par un avenant, ou tous ceux d'une commande annulée
 * (VF-92, EF-37).
 */
public record RetirerEnvoisBonCommande(LocataireId locataire, BonsDepassesVue bons) {

    public RetirerEnvoisBonCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(bons, "bons");
    }
}
