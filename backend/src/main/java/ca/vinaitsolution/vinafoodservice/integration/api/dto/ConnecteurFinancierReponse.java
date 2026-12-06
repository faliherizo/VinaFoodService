package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * Connecteur financier (VF-27) : réglage (nom du secret, jamais sa valeur), santé, prochains chargements planifiés, fraîcheur des
 * données comptables et version.
 */
public record ConnecteurFinancierReponse(ReglageFinancierReponse reglage, SanteFinanciereReponse sante,
                                         ProchainsChargementsFinanciersReponse prochains, FraicheurFinanciereReponse fraicheur,
                                         long version) {

    /** Stratégie, adresses, nom du secret, échanges assurés, fréquences (heures) et activation. */
    public record ReglageFinancierReponse(String protocole, String adresse, String jeton, String secret, List<String> capacites,
                                          int frequenceBudgetsHeures, int frequenceFacturesHeures, boolean actif) {
    }

    /** Dernier succès, dernier échec et son code, échecs consécutifs, disjoncteur ouvert jusqu'à. */
    public record SanteFinanciereReponse(Instant dernierSucces, Instant dernierEchec, String dernierCode, int echecsConsecutifs,
                                         Instant ouvertJusqua) {
    }

    /** Prochains chargements planifiés (absents : à la demande). */
    public record ProchainsChargementsFinanciersReponse(Instant budgets, Instant factures, Instant paiements) {
    }

    /** Fin du dernier chargement réussi et du dernier échoué ; en retard quand l'échec est le plus récent. */
    public record FraicheurFinanciereReponse(Instant dernierChargement, Instant dernierEchec, boolean enRetard) {
    }
}
