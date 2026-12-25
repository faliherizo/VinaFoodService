package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Map;
import java.util.Objects;

/** Avenant demandé (VF-92) : son identifiant, son motif et les nouvelles quantités commandées, par denrée de la commande. */
public record DemandeAvenant(AvenantId id, MotifAvenant motif, Map<DenreeId, QuantiteCommandee> quantites) {

    public DemandeAvenant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(motif, "motif");
        quantites = Map.copyOf(quantites);
    }
}
