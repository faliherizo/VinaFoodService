package ca.vinaitsolution.vinafoodservice.integration.infrastructure.http;

import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretRefuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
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
import java.util.Objects;
import java.util.Optional;

/**
 * Client OData v4 de la plateforme d'intégration comptable (VF-27, ADR 0161 ; hypothèses H1 à H6, la spécification étant inconnue) :
 * jeton OAuth 2.0 « client credentials » obtenu à chaque opération (secret du coffre {@code client_id:client_secret}, lu à chaud et
 * relu une fois si le serveur d'autorisation le refuse par 401 ou 403, ADR 0188 ; envoyé en HTTP Basic ou dans le corps selon le profil OData du tenant, VF-47, ADR 0175), URL et {@code $filter} composés des seuls noms validés du
 * profil, valeurs encodées,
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
    private static final String FORMULAIRE = "application/x-www-form-urlencoded";
    private static final String OCTROI = "grant_type=client_credentials";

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

    /** Connecteur et profil OData d'une opération : adresses, secret, noms distants et envoi du secret. */
    public record Session(ConnecteurComptable connecteur, ProfilOData.Contenu profil) {

        public Session {
            Objects.requireNonNull(connecteur, "connecteur");
            Objects.requireNonNull(profil, "profil");
        }
    }

    /** Collection lue, et propriété de navigation développée s'il y en a une ({@code $expand}). */
    public record Chemin(NomOData collection, Optional<NomOData> developpe) {

        public Chemin {
            Objects.requireNonNull(collection, "collection");
            Objects.requireNonNull(developpe, "developpe");
        }
    }

    /** Lignes de la collection, modifiées depuis l'instant s'il y en a un ({@code $filter=<champ du profil> ge …}). */
    public List<JsonNode> lire(Session session, Chemin chemin, Optional<Instant> depuis) {
        Map<String, String> entetes = entetes(session);
        URI base = base(session.connecteur());
        URI page = URI.create(base + "/" + chemin.collection() + requete(chemin, depuis.map(instant -> filtre(session.profil(), instant))));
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

    /** Écrit une ligne dans la collection ; 2xx ou 409 (déjà reçue sous cette clé) valent accusé de réception. */
    public void ecrire(Session session, NomOData collection, String cle, Map<String, Object> ligne) {
        Map<String, String> entetes = new HashMap<>(entetes(session));
        entetes.put(IDEMPOTENCE, cle);
        entetes.put("Content-Type", "application/json");
        ClientHttpEchanges.Reponse reponse = client.appeler(URI.create(base(session.connecteur()) + "/" + collection), entetes,
                json.writeValueAsBytes(ligne));
        if (reponse.statut() != CONFLIT) {
            verifier(reponse);
        }
    }

    /** Jeton puis document de métadonnées, rendu tel quel : connexion et identité vérifiées, sans effet dans le système comptable. */
    public String metadonnees(Session session) {
        return new String(verifier(client.appeler(URI.create(base(session.connecteur()) + "/$metadata"), entetes(session), null)).corps(),
                StandardCharsets.UTF_8);
    }

    private Map<String, String> entetes(Session session) {
        ConnecteurComptable connecteur = session.connecteur();
        ReferenceSecret reference = connecteur.parametres().acces().secret().orElseThrow(SecretIntrouvable::new);
        URI jeton = autorisee(connecteur, connecteur.parametres().acces().jeton());
        ClientHttpEchanges.Reponse reponse = secrets.utiliser(connecteur.locataire(), reference, secret -> jeton(session, jeton, secret));
        if (!reponse.estReussie()) {
            throw new EchangeEchoue(EchangeEchoue.AUTHENTIFICATION_REFUSEE);
        }
        JsonNode acces = arbre(reponse.corps()).path("access_token");
        if (!acces.isString() || acces.asString().isBlank()) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
        return Map.of("Authorization", "Bearer " + acces.asString(), "Accept", "application/json");
    }

    /** Demande de jeton ; un refus 401 ou 403 désigne le secret, que l'appelant relit au coffre une fois. */
    private ClientHttpEchanges.Reponse jeton(Session session, URI jeton, ValeurSecrete secret) {
        String identifiants = secret.valeur();
        if (identifiants.indexOf(':') <= 0) {
            throw new SecretIntrouvable();
        }
        ClientHttpEchanges.Reponse reponse = session.profil().envoiSecret() == EnvoiSecret.CORPS
                ? client.appeler(jeton, Map.of("Content-Type", FORMULAIRE, "Accept", "application/json"), dansLeCorps(identifiants))
                : client.appeler(jeton, Map.of("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                        identifiants.getBytes(StandardCharsets.UTF_8)), "Content-Type", FORMULAIRE, "Accept", "application/json"),
                        OCTROI.getBytes(StandardCharsets.UTF_8));
        if (reponse.statut() == NON_AUTHENTIFIE || reponse.statut() == INTERDIT) {
            throw new SecretRefuse(EchangeEchoue.AUTHENTIFICATION_REFUSEE);
        }
        return reponse;
    }

    /** Identifiants du client dans le formulaire (RFC 6749 § 2.3.1), chacun encodé. */
    private static byte[] dansLeCorps(String secret) {
        int separateur = secret.indexOf(':');
        return (OCTROI + "&client_id=" + encoder(secret.substring(0, separateur)) + "&client_secret="
                + encoder(secret.substring(separateur + 1))).getBytes(StandardCharsets.UTF_8);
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

    /** Options de requête : {@code $expand} de la navigation, puis {@code $filter} ; les noms sont validés, la date encodée. */
    private static String requete(Chemin chemin, Optional<String> filtre) {
        List<String> options = new ArrayList<>();
        chemin.developpe().ifPresent(navigation -> options.add("$expand=" + navigation));
        filtre.ifPresent(options::add);
        return options.isEmpty() ? "" : "?" + String.join("&", options);
    }

    private static String filtre(ProfilOData.Contenu profil, Instant depuis) {
        return "$filter=" + encoder(profil.filtreIncremental() + " ge " + depuis);
    }

    private static String encoder(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
