package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Fraîcheur des données comptables (VF-27, maquette 18) : fin du dernier chargement réussi et du dernier chargement échoué, toutes
 * données confondues. Les données sont en retard quand le dernier échange a échoué après le dernier succès.
 */
public record FraicheurComptable(Optional<Instant> dernierSucces, Optional<Instant> dernierEchec) {

    public static final FraicheurComptable INCONNUE = new FraicheurComptable(Optional.empty(), Optional.empty());

    public FraicheurComptable {
        Objects.requireNonNull(dernierSucces, "dernierSucces");
        Objects.requireNonNull(dernierEchec, "dernierEchec");
    }

    public boolean estEnRetard() {
        return dernierEchec.filter(echec -> dernierSucces.map(echec::isAfter).orElse(true)).isPresent();
    }
}
