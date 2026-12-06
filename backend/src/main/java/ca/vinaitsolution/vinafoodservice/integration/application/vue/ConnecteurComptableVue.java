package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Connecteur financier lu pour l'écran d'administration (VF-27) : réglage (le nom du secret, jamais sa valeur), santé, prochains
 * chargements planifiés, fraîcheur des données et version.
 */
public record ConnecteurComptableVue(ReglageComptableVue reglage, SanteComptableVue sante, ProchainsChargementsVue prochains,
                                     FraicheurComptableVue fraicheur, long version) {

    /** Stratégie, adresses, nom du secret, échanges assurés, cadences et activation. */
    public record ReglageComptableVue(String protocole, Optional<String> adresse, Optional<String> jeton, Optional<String> secret,
                                      List<String> capacites, CadencesVue cadences, boolean actif) {

        public ReglageComptableVue {
            capacites = List.copyOf(capacites);
        }
    }

    /** Cadences, en heures (0 : à la demande). */
    public record CadencesVue(int budgetsHeures, int facturesHeures) {
    }

    /** Dernier succès, dernier échec et son code, échecs consécutifs, disjoncteur ouvert jusqu'à. */
    public record SanteComptableVue(Optional<Instant> dernierSucces, Optional<Instant> dernierEchec, Optional<String> dernierCode,
                                    int echecsConsecutifs, Optional<Instant> ouvertJusqua) {
    }

    /** Prochain chargement planifié de chaque donnée ; vide : à la demande. */
    public record ProchainsChargementsVue(Optional<Instant> budgets, Optional<Instant> factures, Optional<Instant> paiements) {
    }

    public ConnecteurComptableVue {
        Objects.requireNonNull(reglage, "reglage");
        Objects.requireNonNull(sante, "sante");
        Objects.requireNonNull(prochains, "prochains");
        Objects.requireNonNull(fraicheur, "fraicheur");
    }
}
