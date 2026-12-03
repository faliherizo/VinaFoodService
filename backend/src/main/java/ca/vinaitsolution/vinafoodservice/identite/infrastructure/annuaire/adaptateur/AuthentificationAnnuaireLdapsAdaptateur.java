package ca.vinaitsolution.vinafoodservice.identite.infrastructure.annuaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeGroupesAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;
import com.unboundid.ldap.sdk.Filter;
import com.unboundid.ldap.sdk.LDAPConnection;
import com.unboundid.ldap.sdk.LDAPConnectionOptions;
import com.unboundid.ldap.sdk.LDAPException;
import com.unboundid.ldap.sdk.LDAPSearchException;
import com.unboundid.ldap.sdk.NameResolver;
import com.unboundid.ldap.sdk.ResultCode;
import com.unboundid.ldap.sdk.SearchRequest;
import com.unboundid.ldap.sdk.SearchResult;
import com.unboundid.ldap.sdk.SearchResultEntry;
import com.unboundid.ldap.sdk.SearchScope;
import com.unboundid.util.ssl.HostNameSSLSocketVerifier;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collection;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Liaison LDAPS à l'Active Directory de l'organisme (DV-4.3, ADR 0045), par UnboundID LDAP SDK.
 * <ul>
 *   <li>TLS seulement ({@code ldaps://}, jamais StartTLS) ; confiance = l'AC de l'organisme et elle seule ; nom d'hôte vérifié ;</li>
 *   <li>hôte résolu UNE fois par connexion, chaque adresse confrontée aux réseaux permis par l'exploitation, puis connexion à l'adresse
 *   ainsi vérifiée — jamais une seconde résolution (rebinding DNS) — en gardant le nom pour la vérification du certificat ; port parmi
 *   les ports permis (636, 3269 par défaut) ; délais de connexion et de réponse bornés ; aucune référence suivie ;</li>
 *   <li>recherche par le compte de service avec un filtre construit par l'API ({@link Filter#createEqualityFilter}, échappement
 *   RFC 4515), 2 résultats au plus (ambigu = refus) ; liaison au DN trouvé avec le mot de passe de la personne, sur une connexion à
 *   part ; groupes {@code (member=<DN>)} sous la base des groupes, {@value #GROUPES_MAXIMUM} au plus (au-delà :
 *   {@link TropDeGroupesAnnuaire}) ;</li>
 *   <li>liaisons simultanées bornées par un sémaphore, comme Argon2id (API4:2023) ; la sonde de disponibilité passe par les mêmes
 *   permis.</li>
 * </ul>
 * Mot de passe refusé, identifiant inconnu ou ambigu : rien. Toute autre erreur (réseau, TLS, compte de service, secret absent) :
 * {@link AnnuaireIndisponible}, sans détail (ni secret, ni DN, ni identifiant dans l'exception).
 */
public class AuthentificationAnnuaireLdapsAdaptateur implements AuthentificationAnnuaire {

    static final int GROUPES_MAXIMUM = 500;
    static final String SATURE = "identite.connexion.capacite-depassee";
    private static final int RESULTATS_MAXIMUM = 2;
    private static final String AUCUN_ATTRIBUT = "1.1";
    private static final String MEMBRE = "member";

    private final SecretsAnnuaireAdaptateur secrets;
    private final Reglages reglages;
    private final NameResolver resolveur;
    private final Semaphore permis;

    /** Destinations permises, délais et liaisons simultanées. */
    public record Reglages(Destinations destinations, Duration delaiConnexion, Duration delaiReponse, Concurrence concurrence) {

        public Reglages {
            Objects.requireNonNull(destinations, "destinations");
            Objects.requireNonNull(delaiConnexion, "delaiConnexion");
            Objects.requireNonNull(delaiReponse, "delaiReponse");
            Objects.requireNonNull(concurrence, "concurrence");
        }
    }

    /** Réseaux où un annuaire peut se trouver (destinations du tunnel) et ports LDAPS permis, fixés par l'exploitation (SSRF). */
    public record Destinations(List<PlageReseau> reseaux, Set<Integer> ports) {

        public Destinations {
            reseaux = List.copyOf(reseaux);
            ports = Set.copyOf(ports);
        }
    }

    /** Liaisons simultanées par instance et attente d'un permis. */
    public record Concurrence(int liaisonsSimultanees, Duration attente) {
    }

    /** Travail fait sous un permis, avec le secret du compte de service. */
    @FunctionalInterface
    private interface SousPermis<T> {
        T executer(String secret) throws LDAPException, GeneralSecurityException, IOException;
    }

    public AuthentificationAnnuaireLdapsAdaptateur(SecretsAnnuaireAdaptateur secrets, Reglages reglages) {
        this(secrets, reglages, LDAPConnectionOptions.DEFAULT_NAME_RESOLVER);
    }

    /** Avec un résolveur de noms désigné (essais : noms fictifs, résolution changeante). */
    AuthentificationAnnuaireLdapsAdaptateur(SecretsAnnuaireAdaptateur secrets, Reglages reglages, NameResolver resolveur) {
        this.secrets = Objects.requireNonNull(secrets, "secrets");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.resolveur = Objects.requireNonNull(resolveur, "resolveur");
        this.permis = new Semaphore(reglages.concurrence().liaisonsSimultanees());
    }

    @Override
    public Optional<PersonneAnnuaireVue> authentifier(LocataireId locataire, ParametresAnnuaire.Configuration configuration,
                                                      SujetUtilisateur identifiant, MotDePasse motDePasse) {
        return sousPermis(locataire, secret -> lier(configuration, secret, identifiant, motDePasse));
    }

    @Override
    public void verifierDisponibilite(LocataireId locataire, ParametresAnnuaire.Configuration configuration) {
        sousPermis(locataire, secret -> sonder(configuration, secret));
    }

    private <T> T sousPermis(LocataireId locataire, SousPermis<T> travail) {
        String secret = secrets.secret(locataire).orElseThrow(AnnuaireIndisponible::new);
        if (!acquerir()) {
            throw new CapaciteDepassee(SATURE, Duration.ofSeconds(1));
        }
        try {
            return travail.executer(secret);
        } catch (LDAPException | GeneralSecurityException | IOException panne) {
            throw new AnnuaireIndisponible();
        } finally {
            permis.release();
        }
    }

    /** Le compte de service se lie : l'annuaire répond, sa confiance TLS et le secret valent. */
    private Boolean sonder(ParametresAnnuaire.Configuration configuration, String secret)
            throws LDAPException, GeneralSecurityException, IOException {
        try (LDAPConnection service = connecter(configuration.url(), tls(configuration.autorite().certificats()))) {
            service.bind(configuration.compteService().valeur(), secret);
            return Boolean.TRUE;
        }
    }

    private Optional<PersonneAnnuaireVue> lier(ParametresAnnuaire.Configuration configuration, String secret, SujetUtilisateur identifiant,
                                               MotDePasse motDePasse) throws LDAPException, GeneralSecurityException, IOException {
        SSLSocketFactory tls = tls(configuration.autorite().certificats());
        try (LDAPConnection service = connecter(configuration.url(), tls)) {
            service.bind(configuration.compteService().valeur(), secret);
            Optional<String> nom = chercher(service, configuration.recherche(), identifiant);
            Optional<NomDistinctif> lu = nom.flatMap(AuthentificationAnnuaireLdapsAdaptateur::lire);
            if (lu.isEmpty() || !verifier(configuration.url(), tls, nom.get(), motDePasse)) {
                return Optional.empty();
            }
            return Optional.of(new PersonneAnnuaireVue(lu.get(), groupes(service, configuration.recherche(), nom.get())));
        }
    }

    private Optional<String> chercher(LDAPConnection service, ParametresAnnuaire.Recherche recherche, SujetUtilisateur identifiant)
            throws LDAPException {
        Filter filtre = Filter.createANDFilter(Filter.createPresenceFilter("objectClass"),
                Filter.createEqualityFilter(recherche.attributIdentifiant().valeur(), identifiant.valeur()));
        SearchRequest demande = new SearchRequest(recherche.basePersonnes().valeur(), SearchScope.SUB, filtre, AUCUN_ATTRIBUT);
        demande.setSizeLimit(RESULTATS_MAXIMUM);
        demande.setTimeLimitSeconds(Math.toIntExact(Math.max(1, reglages.delaiReponse().toSeconds())));
        try {
            SearchResult resultat = service.search(demande);
            return resultat.getEntryCount() == 1 ? Optional.of(resultat.getSearchEntries().getFirst().getDN()) : Optional.empty();
        } catch (LDAPSearchException trop) {
            if (trop.getResultCode() == ResultCode.SIZE_LIMIT_EXCEEDED) {
                return Optional.empty();
            }
            throw trop;
        }
    }

    /** Liaison au nom de la personne, sur une connexion à part : le compte de service garde la sienne. */
    private boolean verifier(UrlAnnuaire url, SSLSocketFactory tls, String nom, MotDePasse motDePasse)
            throws LDAPException, IOException {
        try (LDAPConnection personne = connecter(url, tls)) {
            personne.bind(nom, motDePasse.reveler());
            return true;
        } catch (LDAPException refus) {
            if (refus.getResultCode() == ResultCode.INVALID_CREDENTIALS) {
                return false;
            }
            throw refus;
        }
    }

    private Set<NomDistinctif> groupes(LDAPConnection service, ParametresAnnuaire.Recherche recherche, String nom) throws LDAPException {
        SearchRequest demande = new SearchRequest(recherche.baseGroupes().valeur(), SearchScope.SUB,
                Filter.createEqualityFilter(MEMBRE, nom), AUCUN_ATTRIBUT);
        demande.setSizeLimit(GROUPES_MAXIMUM);
        try {
            return service.search(demande).getSearchEntries().stream().map(SearchResultEntry::getDN)
                    .map(AuthentificationAnnuaireLdapsAdaptateur::lire).flatMap(Optional::stream).collect(Collectors.toUnmodifiableSet());
        } catch (LDAPSearchException trop) {
            if (trop.getResultCode() == ResultCode.SIZE_LIMIT_EXCEEDED) {
                throw new TropDeGroupesAnnuaire();
            }
            throw trop;
        }
    }

    /** Nom rendu par l'annuaire, s'il a une forme que la plateforme sait comparer ; sinon écarté. */
    static Optional<NomDistinctif> lire(String nom) {
        try {
            return Optional.of(new NomDistinctif(nom));
        } catch (IllegalArgumentException illisible) {
            return Optional.empty();
        }
    }

    /**
     * Connexion à l'adresse vérifiée (jamais re-résolue) ; le nom reste celui que le certificat doit porter
     * ({@link HostNameSSLSocketVerifier}).
     */
    private LDAPConnection connecter(UrlAnnuaire url, SSLSocketFactory tls) throws LDAPException, IOException {
        if (!reglages.destinations().ports().contains(url.port())) {
            throw new IOException("port d'annuaire hors des ports permis");
        }
        InetAddress adresse = adresseVerifiee(url.hote());
        LDAPConnectionOptions options = new LDAPConnectionOptions();
        options.setConnectTimeoutMillis(Math.toIntExact(reglages.delaiConnexion().toMillis()));
        options.setResponseTimeoutMillis(reglages.delaiReponse().toMillis());
        options.setFollowReferrals(false);
        options.setSSLSocketVerifier(new HostNameSSLSocketVerifier(true));
        LDAPConnection connexion = new LDAPConnection(tls, options);
        try {
            connexion.connect(url.hote(), adresse, url.port(), options.getConnectTimeoutMillis());
            return connexion;
        } catch (LDAPException refus) {
            connexion.close();
            throw refus;
        }
    }

    /** Toutes les adresses de l'hôte doivent appartenir à un réseau permis (SSRF, ADR 0045) ; la première sert à la connexion. */
    private InetAddress adresseVerifiee(String hote) throws UnknownHostException {
        InetAddress[] adresses = resolveur.getAllByName(hote);
        boolean estPermis = adresses.length > 0 && Arrays.stream(adresses).allMatch(this::estPermise);
        if (!estPermis) {
            throw new UnknownHostException("hôte d'annuaire hors des réseaux permis");
        }
        return adresses[0];
    }

    private boolean estPermise(InetAddress adresse) {
        Collection<PlageReseau> reseaux = reglages.destinations().reseaux();
        return AdresseReseau.lire(adresse.getHostAddress()).filter(lue -> reseaux.stream().anyMatch(reseau -> reseau.contient(lue)))
                .isPresent();
    }

    /** Confiance limitée aux certificats de l'AC de l'organisme : jamais le magasin de la JVM. */
    static SSLSocketFactory tls(List<X509Certificate> autorites) throws GeneralSecurityException, IOException {
        KeyStore magasin = KeyStore.getInstance(KeyStore.getDefaultType());
        magasin.load(null, null);
        for (int rang = 0; rang < autorites.size(); rang++) {
            magasin.setCertificateEntry("ac-" + rang, autorites.get(rang));
        }
        TrustManagerFactory confiance = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        confiance.init(magasin);
        SSLContext contexte = SSLContext.getInstance("TLS");
        contexte.init(null, confiance.getTrustManagers(), new SecureRandom());
        return contexte.getSocketFactory();
    }

    private boolean acquerir() {
        try {
            return permis.tryAcquire(reglages.concurrence().attente().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
