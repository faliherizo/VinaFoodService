package ca.vinaitsolution.vinafoodservice.integration.infrastructure.fournisseur.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurFournisseur;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixTireeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PrixTireVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.SecretRefuse;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientHttpEchanges;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API REST JSON générique et documentée des fournisseurs (protocole {@value #CODE}, ADR 0157) : {@code GET {adresse}/prix} rend
 * {@code {"enVigueurLe": "AAAA-MM-JJ", "prix": [{"codeProduit": "…", "prix": "12.50"}]}} (au plus {@value #PRIX_MAXIMUM} prix) ;
 * {@code POST {adresse}/bons} reçoit le bon en JSON avec l'en-tête {@code Idempotency-Key} = numéro de commande, suivi de {@code -An}
 * pour l'avenant n (VF-92) (2xx ou 409 : reçu) ;
 * {@code GET {adresse}/sante} répond 2xx. Authentification par jeton porteur, la version courante du secret du connecteur lue à chaud au
 * coffre ; un refus 401 ou 403 fait relire le secret une fois et rejouer l'appel (ADR 0188). L'hôte est revérifié contre la liste du
 * tenant à chaque appel : retirer un hôte coupe ses connecteurs.
 */
public class ConnecteurRestJsonAdaptateur implements ConnecteurFournisseur {

    public static final String CODE = "rest-json";
    static final int PRIX_MAXIMUM = 5_000;
    static final String IDEMPOTENCE = "Idempotency-Key";
    static final int NON_AUTORISE = 401;
    static final int INTERDIT = 403;

    private final ClientHttpEchanges client;
    private final SecretsConnecteurs secrets;
    private final ListeHotesAutorisesRepository hotes;
    private final JsonMapper json;

    /** Liste publiée par le fournisseur. */
    record ListeJson(String enVigueurLe, List<PrixJson> prix) {
    }

    /** Prix publié : code produit et prix (texte ou nombre). */
    record PrixJson(String codeProduit, String prix) {
    }

    public ConnecteurRestJsonAdaptateur(ClientHttpEchanges client, SecretsConnecteurs secrets, ListeHotesAutorisesRepository hotes,
                                        JsonMapper json) {
        this.client = client;
        this.secrets = secrets;
        this.hotes = hotes;
        this.json = json;
    }

    @Override
    public CodeProtocole protocole() {
        return new CodeProtocole(CODE);
    }

    @Override
    public boolean exigeAdresse() {
        return true;
    }

    @Override
    public ListePrixTireeVue tirerPrix(Connecteur connecteur) {
        ClientHttpEchanges.Reponse reponse = appeler(connecteur, "/prix", null, Map.of());
        try {
            ListeJson liste = json.readValue(reponse.corps(), ListeJson.class);
            if (liste.enVigueurLe() == null || liste.prix() == null || liste.prix().size() > PRIX_MAXIMUM
                    || liste.prix().stream().anyMatch(prix -> prix == null || prix.codeProduit() == null || prix.prix() == null)) {
                throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
            }
            return new ListePrixTireeVue(LocalDate.parse(liste.enVigueurLe()), liste.prix().stream()
                    .map(prix -> new PrixTireVue(prix.codeProduit(), prix.prix())).toList());
        } catch (JacksonException | DateTimeParseException illisible) {
            throw new EchangeEchoue(EchangeEchoue.REPONSE_ILLISIBLE);
        }
    }

    @Override
    public void envoyerBon(Connecteur connecteur, EnvoiBon envoi) {
        ClientHttpEchanges.Reponse reponse = authentifie(connecteur, adresse(connecteur, "/bons"), Map.of(IDEMPOTENCE,
                envoi.destination().cleIdempotence(), "Content-Type", "application/json"),
                envoi.destination().contenu().getBytes(StandardCharsets.UTF_8));
        if (!reponse.estReussie() && reponse.statut() != 409) {
            throw new EchangeEchoue(EchangeEchoue.REFUS_FOURNISSEUR);
        }
    }

    @Override
    public void tester(Connecteur connecteur) {
        appeler(connecteur, "/sante", null, Map.of());
    }

    private ClientHttpEchanges.Reponse appeler(Connecteur connecteur, String chemin, byte[] corps, Map<String, String> entetes) {
        ClientHttpEchanges.Reponse reponse = authentifie(connecteur, adresse(connecteur, chemin), entetes, corps);
        if (!reponse.estReussie()) {
            throw new EchangeEchoue(EchangeEchoue.REFUS_FOURNISSEUR);
        }
        return reponse;
    }

    private URI adresse(Connecteur connecteur, String chemin) {
        AdresseConnecteur adresse = connecteur.parametres().adresse().orElseThrow(() -> new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE));
        if (!hotes.charger(connecteur.locataire()).hotes().permet(adresse.hote())) {
            throw new EchangeEchoue(EchangeEchoue.ADRESSE_REFUSEE);
        }
        return URI.create(adresse.valeur() + chemin);
    }

    /** Appel authentifié par le secret courant ; 401 ou 403 : le secret est relu au coffre une fois, puis l'appel rejoué. */
    private ClientHttpEchanges.Reponse authentifie(Connecteur connecteur, URI adresse, Map<String, String> autres, byte[] corps) {
        ReferenceSecret reference = connecteur.parametres().secret().orElseThrow(SecretIntrouvable::new);
        return secrets.utiliser(connecteur.locataire(), reference, secret -> {
            ClientHttpEchanges.Reponse reponse = client.appeler(adresse, entetes(secret, autres), corps);
            if (reponse.statut() == NON_AUTORISE || reponse.statut() == INTERDIT) {
                throw new SecretRefuse(EchangeEchoue.REFUS_FOURNISSEUR);
            }
            return reponse;
        });
    }

    private static Map<String, String> entetes(ValeurSecrete secret, Map<String, String> autres) {
        Map<String, String> entetes = new HashMap<>(autres);
        entetes.put("Authorization", "Bearer " + secret.valeur());
        entetes.put("Accept", "application/json");
        return entetes;
    }
}
