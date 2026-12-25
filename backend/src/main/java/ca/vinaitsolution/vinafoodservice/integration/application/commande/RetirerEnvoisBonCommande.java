package ca.vinaitsolution.vinafoodservice.integration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;

import java.util.Objects;
import java.util.UUID;

/**
 * Retire les envois non accusés des bons d'une commande antérieurs à l'avenant {@code jusqua} (exclu) : bons remplacés par cet avenant,
 * ou tous ceux d'une commande annulée (VF-92, EF-37).
 */
public record RetirerEnvoisBonCommande(LocataireId locataire, UUID commande, int jusqua) {

    public RetirerEnvoisBonCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        if (jusqua < 0 || jusqua > EnvoisBons.TOUS) {
            throw new IllegalArgumentException("Avenant hors bornes");
        }
    }
}
