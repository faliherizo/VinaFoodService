package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.SecretsConnecteurs;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client OData v4 de la plateforme d'intégration comptable (VF-27, ADR 0161 ; hypothèses H1 à H6, la spécification étant inconnue) :
 * jeton OAuth 2.0 « client credentials » obtenu à chaque opération (secret du coffre {@code client_id:client_secret} en HTTP Basic),
 * lectures paginées par {@code @odata.nextLink} sur le même hôte (au plus {@value #PAGES_MAXIMUM} pages et 5 000 lignes), écritures
 * idempotentes par l'en-tête {@value #IDEMPOTENCE}. Adresses revérifiées contre la liste du tenant à chaque appel ; ni jeton ni secret
 * ne sortent de cette classe.
 */
public class ClientODataComptable {

    public static final String IDEMPOTENCE = "Idempotency-Key";
    static final int PAGES_MAXIMUM = 20;
    static final int LIGNES_MAXIMUM = 5_000;
    private static final int CONFLIT = 409;
    private static final int NON_AUTHENTIFIE = 401;
    private static final int INTERDIT = 403;

    private final ClientHttpEchanges client;
    private final SecretsConnecteurs secrets;
    private final ListeHotesAutorisesRepository hotes;
    private final JsonMapper json;

    public ClientODataComptable(ClientHttpEchanges client, SecretsConnecteurs secrets, ListeHotesAutorisesRepository hotes, JsonMapper json) {
        this.client = client;
        this.secrets = secrets;
        this.hotes = hotes;
        this.json = json;
    }

    /** Lignes de l'ensemble, modifiées depuis l'instant s'il y en a un ({@code $filter=LastChangeDateTime ge …}). */
    public List<JsonNode> lire(ConnecteurComptable connecteur, String ensemble, Optional<Instant> depuis) {
        Map<String, String> entetes = entetes(connecteur);
        URI base = base(connecteur);
        URI page = URI.create(base + "/" + ensemble + depuis.map(ClientODataComptable::filtre).map(f -> separateur(ensemble) + f).orElse(""));
        List<JsonNode> lignes = new ArrayList<>();
        for (int numero = 1; page != null; numero++) {
            if (numero > PAGES_MAXIMUM) {
                throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
            }
            JsonNode corps = arbre(verifier(client.appeler(page, entetes, null)).corps());
            ajouter(lignes, corps.path("value"));
            page = suivante(base, page, corps.path("@odata.nextLink"));
        }
        return lignes;
    }

    /** Écrit une ligne dans l'ensemble ; 2xx ou 409 (déjà reçue sous cette clé) valent accusé de réception. */
    public void ecrire(ConnecteurComptable connecteur, String ensemble, String cle, Map<String, Object> ligne) {
        Map<String, String> entetes = new HashMap<>(entetes(connecteur));
        entetes.put(IDEMPOTENCE, cle);
        entetes.put("Content-Type", "application/json");
        ClientHttpEchanges.Reponse reponse = client.appeler(URI.create(base(connecteur) + "/" + ensemble), entetes,
                json.writeValueAsBytes(ligne));
        if (reponse.statut() != CONFLIT) {
            verifier(reponse);
        }
    }

    /** Jeton et document de métadonnées : connexion et identité vérifiées, sans effet dans le système comptable. */
    public void tester(ConnecteurComptable connecteur) {
        verifier(client.appeler(URI.create(base(connecteur) + "/$metadata"), entetes(connecteur), null));
    }

    private Map<String, String> entetes(ConnecteurComptable connecteur) {
        String secret = connecteur.parametres().acces().secret().flatMap(reference -> secrets.secret(connecteur.locataire(), reference))
                .filter(valeur -> valeur.indexOf(':') > 0).orElseThrow(() -> new EchangeEchoue(EchangeEchoue.SECRET_ABSENT));
        URI jeton = autorisee(connecteur, connecteur.parametres().acces().jeton());
        Map<String, String> demande = Map.of("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                secret.getBytes(StandardCharsets.UTF_8)), "Content-Type", "application/x-www-form-urlencoded", "Accept", "application/json");
        ClientHttpEchanges.Reponse reponse = client.appeler(jeton, demande, "grant_type=client_credentials".getBytes(StandardCharsets.UTF_8));
        if (!reponse.estReussie()) {
            throw new EchangeEchoue(EchangeEchoue.AUTHENTIFICATION_REFUSEE);
        }
        JsonNode acces = arbre(reponse.corps()).path("access_token");
        if (!acces.isString() || acces.asString().isBlank()) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
        return Map.of("Authorization", "Bearer " + acces.asString(), "Accept", "application/json");
    }

    private URI base(ConnecteurComptable connecteur) {
        return autorisee(connecteur, connecteur.parametres().acces().adresse());
    }

    private URI autorisee(ConnecteurComptable connecteur, Optional<AdresseConnecteur> adresse) {
        AdresseConnecteur cible = adresse.orElseThrow(() -> new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE));
        if (!hotes.charger(connecteur.locataire()).hotes().permet(cible.hote())) {
            throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
        }
        return URI.create(cible.valeur());
    }

    private static ClientHttpEchanges.Reponse verifier(ClientHttpEchanges.Reponse reponse) {
        if (reponse.statut() == NON_AUTHENTIFIE || reponse.statut() == INTERDIT) {
            throw new EchangeEchoue(EchangeEchoue.AUTHENTIFICATION_REFUSEE);
        }
        if (!reponse.estReussie()) {
            throw new EchangeEchoue(EchangeEchoue.REFUS_COMPTABLE);
        }
        return reponse;
    }

    private JsonNode arbre(byte[] corps) {
        try {
            JsonNode arbre = json.readTree(corps);
            if (arbre == null || !arbre.isObject()) {
                throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
            }
            return arbre;
        } catch (JacksonException illisible) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
    }

    private static void ajouter(List<JsonNode> lignes, JsonNode valeurs) {
        if (!valeurs.isArray() || lignes.size() + valeurs.size() > LIGNES_MAXIMUM) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
        valeurs.forEach(lignes::add);
    }

    /** Lien de la page suivante, résolu contre la page courante ; un autre hôte ou un autre schéma que la base est refusé. */
    private static URI suivante(URI base, URI courante, JsonNode lien) {
        if (lien.isMissingNode() || lien.isNull()) {
            return null;
        }
        if (!lien.isString()) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
        try {
            URI suivante = courante.resolve(lien.asString());
            if (!base.getScheme().equals(suivante.getScheme()) || !base.getAuthority().equals(suivante.getAuthority())) {
                throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
            }
            return suivante;
        } catch (IllegalArgumentException malforme) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
    }

    private static String separateur(String ensemble) {
        return ensemble.contains("?") ? "&" : "?";
    }

    private static String filtre(Instant depuis) {
        return "$filter=" + URLEncoder.encode("LastChangeDateTime ge " + depuis, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
