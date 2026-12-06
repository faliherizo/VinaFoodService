package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Connecteur d'un fournisseur (VF-28) : fournisseur (code et nom, vides s'il n'est plus connu), réglage (le secret n'est que son nom
 * de référence), santé et version (à renvoyer en If-Match).
 */
public record ConnecteurFournisseurReponse(UUID fournisseur, String fournisseurCode, String fournisseurNom,
                                           ReglageConnecteurReponse reglage, SanteConnecteurReponse sante, long version) {

    /** Stratégie, adresse de base, nom du secret, échanges assurés, fréquence de tirage en heures (0 : à la demande), activation. */
    public record ReglageConnecteurReponse(String protocole, String adresse, String secret, List<String> capacites,
                                           int frequenceHeures, boolean actif) {
    }

    /** Dernier succès, dernier échec et son code, échecs consécutifs, disjoncteur ouvert jusqu'à, prochain tirage, lignes en quarantaine. */
    public record SanteConnecteurReponse(Instant dernierSucces, Instant dernierEchec, String dernierCode, int echecsConsecutifs,
                                         Instant ouvertJusqua, Instant prochainTirage, int quarantaine) {
    }
}
