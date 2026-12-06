package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne d'un rapport : clé et libellé de l'axe (vides pour l'organisation, un repas ou un prestataire absent, et pour le total),
 * valeurs arrondies et écart du coût par portion à celui du total (EF-15).
 */
public record LigneRapportVue(Optional<UUID> cle, Optional<String> libelle, LigneRapport valeurs, Optional<BigDecimal> ecartMoyenne) {

    public LigneRapportVue {
        Objects.requireNonNull(cle, "cle");
        Objects.requireNonNull(libelle, "libelle");
        Objects.requireNonNull(valeurs, "valeurs");
        Objects.requireNonNull(ecartMoyenne, "ecartMoyenne");
    }
}
