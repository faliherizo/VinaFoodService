package ca.vinaitsolution.vinafoodservice.identite.infrastructure.annuaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.CapaciteDepassee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IssueConnexionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ConnexionRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeGroupesAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AuthentificationAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AuthentificationAnnuaireContrat;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionAnnuaireCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ConclureAuthentificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.OuvrirSessionAnnuaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CodesLocatairesFixes;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CompteAnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.EmetteurSessionLocaleFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.GenerateurJetonReinitialisationFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.HachageMotDePasseFactice;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ParametresSessionMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.SecondFacteurMemoire;
import ca.vinaitsolution.vinafoodservice.support.CertificatsEssai;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import com.unboundid.ldap.sdk.LDAPConnection;
import com.unboundid.ldap.sdk.Modification;
import com.unboundid.ldap.sdk.ModificationType;
import com.unboundid.ldap.sdk.NameResolver;
import org.bouncycastle.asn1.ASN1Integer;
import org.bouncycastle.asn1.DERSequence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;

import javax.crypto.interfaces.DHPublicKey;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * VM-06 contre un VRAI serveur LDAPS (OpenLDAP en conteneur, TLS avec un certificat d'essai signé par une AC d'essai générée ici) :
 * liaison au nom de la personne, refus du mauvais mot de passe, filtre échappé (RFC 4515), certificat d'une autre AC refusé, LDAP en
 * clair refusé, hôte hors des réseaux permis refusé, groupe retiré dans l'annuaire = rôle retiré à la connexion suivante.
 */
@Tag("integration")
class AuthentificationAnnuaireLdapsTest {

    private static final String ADMIN = "admin-annuaire-essai";
    private static final String MOT_DE_PASSE = "Annuaire-Essai-2026";
    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    /** Nom fictif que seul le résolveur des essais connaît (le DNS du système l'ignore) ; le certificat du serveur le porte. */
    private static final String NOM_FICTIF = "annuaire.vinafood.essai";
    /** Autre nom fictif, résolu vers le même serveur, que le certificat ne porte PAS. */
    private static final String AUTRE_NOM = "autre-nom.vinafood.essai";
    private static final int GROUPES_EN_TROP = AuthentificationAnnuaireLdapsAdaptateur.GROUPES_MAXIMUM + 1;
    private static final CertificatsEssai.Identite SERVEUR = CertificatsEssai.serveur(AnnuaireFabrique.AUTORITE, NOM_FICTIF);
    private static final String LDIF = """
            dn: ou=utilisateurs,dc=demo,dc=local
            objectClass: organizationalUnit
            ou: utilisateurs

            dn: ou=autres,dc=demo,dc=local
            objectClass: organizationalUnit
            ou: autres

            dn: ou=groupes,dc=demo,dc=local
            objectClass: organizationalUnit
            ou: groupes

            dn: uid=jtremblay,ou=utilisateurs,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: jtremblay
            cn: Julie Tremblay
            sn: Tremblay
            userPassword: Annuaire-Essai-2026

            dn: uid=double,ou=utilisateurs,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: double
            cn: Double Un
            sn: Un
            userPassword: Annuaire-Essai-2026

            dn: uid=double,ou=autres,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: double
            cn: Double Deux
            sn: Deux
            userPassword: Annuaire-Essai-2026

            dn: uid=triple,ou=utilisateurs,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: triple
            cn: Triple Un
            sn: Un
            userPassword: Annuaire-Essai-2026

            dn: uid=triple,ou=autres,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: triple
            cn: Triple Deux
            sn: Deux
            userPassword: Annuaire-Essai-2026

            dn: uid=triple,ou=groupes,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: triple
            cn: Triple Trois
            sn: Trois
            userPassword: Annuaire-Essai-2026

            dn: cn=cuisiniers,ou=groupes,dc=demo,dc=local
            objectClass: groupOfNames
            cn: cuisiniers
            member: cn=admin,dc=demo,dc=local
            member: uid=jtremblay,ou=utilisateurs,dc=demo,dc=local

            dn: uid=nombreux,ou=utilisateurs,dc=demo,dc=local
            objectClass: inetOrgPerson
            uid: nombreux
            cn: Membre de nombreux groupes
            sn: Nombreux
            userPassword: Annuaire-Essai-2026

            """ + groupesEnTrop();

    /** {@value #GROUPES_EN_TROP} groupes dont « nombreux » est membre : un de plus que ce que la plateforme lit. */
    private static String groupesEnTrop() {
        StringBuilder ldif = new StringBuilder();
        for (int rang = 0; rang < GROUPES_EN_TROP; rang++) {
            ldif.append("dn: cn=groupe-").append(rang).append(",ou=groupes,dc=demo,dc=local\nobjectClass: groupOfNames\ncn: groupe-")
                    .append(rang).append("\nmember: uid=nombreux,ou=utilisateurs,dc=demo,dc=local\n\n");
        }
        return ldif.toString();
    }

    private static GenericContainer<?> annuaire;

    @BeforeAll
    static void demarrer() {
        annuaire = new GenericContainer<>("osixia/openldap:1.5.0").withCommand("--copy-service")
                .withEnv(Map.of("LDAP_ORGANISATION", "Essai", "LDAP_DOMAIN", "demo.local", "LDAP_ADMIN_PASSWORD", ADMIN,
                        "LDAP_TLS", "true", "LDAP_TLS_CRT_FILENAME", "serveur.crt", "LDAP_TLS_KEY_FILENAME", "serveur.key",
                        "LDAP_TLS_CA_CRT_FILENAME", "ac.crt", "LDAP_TLS_DH_PARAM_FILENAME", "dhparam.pem",
                        "LDAP_TLS_VERIFY_CLIENT", "never", "LDAP_TLS_ENFORCE", "false"))
                .withCopyToContainer(Transferable.of(SERVEUR.certificatPem()), "/container/service/slapd/assets/certs/serveur.crt")
                .withCopyToContainer(Transferable.of(SERVEUR.clePriveePem()), "/container/service/slapd/assets/certs/serveur.key")
                .withCopyToContainer(Transferable.of(AnnuaireFabrique.AUTORITE.certificatPem()),
                        "/container/service/slapd/assets/certs/ac.crt")
                .withCopyToContainer(Transferable.of(parametresDiffieHellman()), "/container/service/slapd/assets/certs/dhparam.pem")
                .withCopyToContainer(Transferable.of(LDIF), "/container/service/slapd/assets/config/bootstrap/ldif/custom/50-essai.ldif")
                .withExposedPorts(389, 636).waitingFor(Wait.forLogMessage(".*slapd starting.*", 1)
                        .withStartupTimeout(Duration.ofMinutes(4)));
        annuaire.start();
    }

    @AfterAll
    static void arreter() {
        annuaire.stop();
    }

    /** Paramètres Diffie-Hellman (groupe prédéfini de 2048 bits du JDK) : le conteneur n'a pas à les générer. */
    private static String parametresDiffieHellman() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("DH");
            generateur.initialize(2048);
            var parametres = ((DHPublicKey) generateur.generateKeyPair().getPublic()).getParams();
            byte[] der = new DERSequence(new ASN1Integer[]{new ASN1Integer(parametres.getP()), new ASN1Integer(parametres.getG())})
                    .getEncoded();
            return "-----BEGIN DH PARAMETERS-----\n" + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                    .encodeToString(der) + "\n-----END DH PARAMETERS-----\n";
        } catch (Exception echec) {
            throw new IllegalStateException(echec);
        }
    }

    private static ParametresAnnuaire.Configuration configuration(int port, CertificatAutorite autorite) {
        return configuration(port, autorite, "dc=demo,dc=local");
    }

    private static ParametresAnnuaire.Configuration configuration(int port, CertificatAutorite autorite, String basePersonnes) {
        return new ParametresAnnuaire.Configuration(UrlAnnuaire.lire("ldaps://localhost:" + port),
                new ParametresAnnuaire.Recherche(new NomDistinctif(basePersonnes), new AttributAnnuaire("uid"),
                        new NomDistinctif(AnnuaireFabrique.GROUPES)), new NomDistinctif("cn=admin,dc=demo,dc=local"), autorite);
    }

    private static ParametresAnnuaire.Configuration configuration() {
        return configuration(annuaire.getMappedPort(636), CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()));
    }

    private static AuthentificationAnnuaireLdapsAdaptateur.Reglages reglages(List<String> reseaux, Set<Integer> ports, int liaisons) {
        return new AuthentificationAnnuaireLdapsAdaptateur.Reglages(new AuthentificationAnnuaireLdapsAdaptateur.Destinations(
                reseaux.stream().map(PlageReseau::lire).toList(), ports), Duration.ofSeconds(3), Duration.ofSeconds(5),
                new AuthentificationAnnuaireLdapsAdaptateur.Concurrence(liaisons, Duration.ofMillis(50)));
    }

    private static Set<Integer> portsDuConteneur() {
        return Set.of(annuaire.getMappedPort(636), annuaire.getMappedPort(389));
    }

    private static AuthentificationAnnuaireLdapsAdaptateur adaptateur(String secret, List<String> reseaux, int liaisons) {
        return new AuthentificationAnnuaireLdapsAdaptateur(new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), secret)),
                reglages(reseaux, portsDuConteneur(), liaisons));
    }

    /** Adaptateur dont le résolveur de noms est celui de l'essai. */
    private static AuthentificationAnnuaireLdapsAdaptateur adaptateur(NameResolver resolveur) {
        return new AuthentificationAnnuaireLdapsAdaptateur(new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), ADMIN)),
                reglages(List.of("127.0.0.0/8", "::1/128"), portsDuConteneur(), 4), resolveur);
    }

    private static ParametresAnnuaire.Configuration configurationVers(String hote) {
        return new ParametresAnnuaire.Configuration(UrlAnnuaire.lire("ldaps://" + hote + ":" + annuaire.getMappedPort(636)),
                configuration().recherche(), configuration().compteService(), configuration().autorite());
    }

    /**
     * Résolveur d'essai : les noms fictifs vont au serveur local (127.0.0.1) ; tout autre nom est inconnu. Compte ses résolutions.
     */
    private static final class ResolveurEssai extends NameResolver {

        private final InetAddress[] adresses;
        private int resolutions;

        private ResolveurEssai(InetAddress... adresses) {
            this.adresses = adresses.clone();
        }

        @Override
        public InetAddress[] getAllByName(String hote) throws UnknownHostException {
            resolutions++;
            if (!hote.endsWith(".vinafood.essai")) {
                throw new UnknownHostException(hote);
            }
            return adresses.clone();
        }

        @Override
        public InetAddress getByName(String hote) throws UnknownHostException {
            InetAddress[] toutes = getAllByName(hote);
            if (toutes.length == 0) {
                throw new UnknownHostException(hote);
            }
            return toutes[0];
        }

        @Override
        public void toString(StringBuilder texte) {
            texte.append("ResolveurEssai");
        }
    }

    private static InetAddress boucleLocale() {
        return InetAddress.getLoopbackAddress();
    }

    private static AuthentificationAnnuaireLdapsAdaptateur adaptateur() {
        return adaptateur(ADMIN, List.of("127.0.0.0/8", "::1/128"), 4);
    }

    private static Optional<PersonneAnnuaireVue> authentifier(AuthentificationAnnuaireLdapsAdaptateur adaptateur, String identifiant,
                                                              String motDePasse) {
        return adaptateur.authentifier(TENANT, configuration(), new SujetUtilisateur(identifiant), new MotDePasse(motDePasse));
    }

    /** Ajoute ou retire la personne du groupe des cuisiniers, par le compte d'administration de l'annuaire (en LDAPS). */
    private static void membreDesCuisiniers(ModificationType type) throws Exception {
        try (LDAPConnection admin = new LDAPConnection(AuthentificationAnnuaireLdapsAdaptateur.tls(
                CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()).certificats()), "localhost",
                annuaire.getMappedPort(636))) {
            admin.bind("cn=admin,dc=demo,dc=local", ADMIN);
            admin.modify("cn=cuisiniers,ou=groupes,dc=demo,dc=local",
                    new Modification(type, "member", "uid=jtremblay,ou=utilisateurs,dc=demo,dc=local"));
        }
    }

    @Test
    void doitLierLaPersonneEnLdapsEtLireSesGroupes() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(adaptateur(), "jtremblay", MOT_DE_PASSE);

        // Assert
        assertThat(personne.orElseThrow().nom().valeur()).isEqualTo("uid=jtremblay,ou=utilisateurs,dc=demo,dc=local");
        assertThat(personne.orElseThrow().groupes()).extracting(NomDistinctif::valeur)
                .containsExactly("cn=cuisiniers,ou=groupes,dc=demo,dc=local");
    }

    @Test
    void doitRefuserUnMauvaisMotDePasse() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(adaptateur(), "jtremblay", "Mauvais-2026");

        // Assert
        assertThat(personne).isEmpty();
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"*", "jtremblay)(uid=*", "*)(objectClass=*", "j*", "inconnu", "jtremblay\\2a"})
    void doitNeutraliserLInjectionDansLeFiltre(String identifiant) {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(adaptateur(), identifiant, MOT_DE_PASSE);

        // Assert
        assertThat(personne).isEmpty();
    }

    @Test
    void doitRefuserUnIdentifiantAmbigu() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(adaptateur(), "double", MOT_DE_PASSE);

        // Assert
        assertThat(personne).isEmpty();
    }

    /** Trois homonymes : l'annuaire dépasse le plafond de 2 résultats demandé (sizeLimitExceeded) — ambigu, donc refusé, sans panne. */
    @Test
    void doitRefuserUnIdentifiantPorteParPlusDeDeuxEntrees() {
        // Act
        Optional<PersonneAnnuaireVue> personne = authentifier(adaptateur(), "triple", MOT_DE_PASSE);

        // Assert
        assertThat(personne).isEmpty();
    }

    /** Base de recherche absente de l'annuaire (noSuchObject) : configuration à corriger, jamais un « identifiant inconnu ». */
    @Test
    void doitSignalerIndisponibleUneBaseDeRechercheAbsenteDeLAnnuaire() {
        // Arrange
        ParametresAnnuaire.Configuration baseAbsente = configuration(annuaire.getMappedPort(636),
                CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()), "ou=inexistante,dc=demo,dc=local");

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur().authentifier(TENANT, baseAbsente,
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE)));
    }

    /** Base des groupes absente de l'annuaire (noSuchObject) : configuration à corriger, jamais une personne « sans groupe ». */
    @Test
    void doitSignalerIndisponibleUneBaseDesGroupesAbsenteDeLAnnuaire() {
        // Arrange
        ParametresAnnuaire.Configuration baseGroupesAbsente = new ParametresAnnuaire.Configuration(configuration().url(),
                new ParametresAnnuaire.Recherche(new NomDistinctif("dc=demo,dc=local"), new AttributAnnuaire("uid"),
                        new NomDistinctif("ou=inexistante,dc=demo,dc=local")), configuration().compteService(), configuration().autorite());

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur().authentifier(TENANT, baseGroupesAbsente,
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE)));
    }

    @Test
    void doitEcarterUnNomRenduParLAnnuaireQueLaPlateformeNeSaitPasComparer() {
        // Act
        Optional<NomDistinctif> nom = AuthentificationAnnuaireLdapsAdaptateur.lire("uid=" + "a".repeat(600) + ",dc=demo,dc=local");

        // Assert
        assertThat(nom).isEmpty();
    }

    /** Fil interrompu pendant l'attente d'un permis : refus de capacité, et l'interruption est rendue au fil (jamais avalée). */
    @Test
    void doitRefuserEtRendreLInterruptionQuandLAttenteDuPermisEstInterrompue() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur adaptateur = adaptateur();
        Thread.currentThread().interrupt();

        // Act
        Throwable refus = catchThrowable(() -> authentifier(adaptateur, "jtremblay", MOT_DE_PASSE));

        // Assert
        assertThat(Thread.interrupted()).isTrue();
        assertThat(refus).isInstanceOf(CapaciteDepassee.class);
    }

    /**
     * Rebinding DNS : le nom n'est connu que du résolveur de l'essai, une fois par connexion (compte de service, puis personne). La
     * liaison aboutit, donc chaque connexion est allée à l'adresse vérifiée — une seconde résolution (par le DNS du système) échouerait.
     */
    @Test
    void doitSeConnecterALAdresseVerifieeSansResoudreUneSecondeFois() {
        // Arrange
        ResolveurEssai resolveur = new ResolveurEssai(boucleLocale());

        // Act
        Optional<PersonneAnnuaireVue> personne = adaptateur(resolveur).authentifier(TENANT, configurationVers(NOM_FICTIF),
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE));

        // Assert
        assertThat(personne).isPresent();
        assertThat(resolveur.resolutions).isEqualTo(2);
    }

    /** Même serveur, même AC, mais un nom que le certificat ne porte pas : la vérification du nom d'hôte refuse la liaison. */
    @Test
    void doitRefuserUnCertificatDeLAutoriteEmisPourUnAutreNom() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur adaptateur = adaptateur(new ResolveurEssai(boucleLocale()));

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur.authentifier(TENANT,
                configurationVers(AUTRE_NOM), new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE)));
    }

    @Test
    void doitRefuserUnHoteSansAucuneAdresse() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur adaptateur = adaptateur(new ResolveurEssai());

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur.verifierDisponibilite(TENANT,
                configurationVers(NOM_FICTIF)));
    }

    @Test
    void doitRefuserUnPortHorsDesPortsPermis() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur ldapsSeulement = new AuthentificationAnnuaireLdapsAdaptateur(
                new SecretsAnnuaireAdaptateur(Map.of(TENANT.valeur(), ADMIN)), reglages(List.of("127.0.0.0/8"), Set.of(636, 3269), 4));

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> authentifier(ldapsSeulement, "jtremblay", MOT_DE_PASSE));
    }

    /** Plus de groupes que la plateforme n'en lit : refus motivé (403), jamais « annuaire indisponible ». */
    @Test
    void doitRefuserParUnMotifExactUnePersonneDeTropNombreuxGroupes() {
        // Act & Assert
        assertThatExceptionOfType(TropDeGroupesAnnuaire.class).isThrownBy(() -> authentifier(adaptateur(), "nombreux", MOT_DE_PASSE));
    }

    /** Le contrat du port contre OpenLDAP réel, en LDAPS (son pendant : la doublure). */
    @Nested
    class Contrat implements AuthentificationAnnuaireContrat {

        @Override
        public AuthentificationAnnuaire annuaire() {
            return adaptateur();
        }

        @Override
        public AuthentificationAnnuaire annuaireEnPanne() {
            return adaptateur("pas-le-secret", List.of("127.0.0.0/8", "::1/128"), 4);
        }

        @Override
        public ParametresAnnuaire.Configuration configuration() {
            return AuthentificationAnnuaireLdapsTest.configuration();
        }

        @Override
        public LocataireId locataire() {
            return TENANT;
        }
    }

    @Test
    void doitRefuserUnCertificatSigneParUneAutreAutorite() {
        // Arrange
        CertificatAutorite etrangere = CertificatAutorite.lire(CertificatsEssai.autorite("AC étrangère").certificatPem());
        ParametresAnnuaire.Configuration configuration = configuration(annuaire.getMappedPort(636), etrangere);

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur().authentifier(TENANT, configuration,
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE)));
    }

    @Test
    void doitRefuserLdapEnClairMemeDerriereUnSchemaLdaps() {
        // Arrange
        ParametresAnnuaire.Configuration enClair = configuration(annuaire.getMappedPort(389),
                CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()));

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> adaptateur().authentifier(TENANT, enClair,
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE)));
    }

    @Test
    void doitRefuserUnHoteHorsDesReseauxPermis() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur restreint = adaptateur(ADMIN, List.of("10.0.0.0/8"), 4);

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> authentifier(restreint, "jtremblay", MOT_DE_PASSE));
    }

    @Test
    void doitRefuserUnCompteDeServiceRefuseParLAnnuaire() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur mauvaisSecret = adaptateur("pas-le-secret", List.of("127.0.0.0/8", "::1/128"), 4);

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> authentifier(mauvaisSecret, "jtremblay", MOT_DE_PASSE));
    }

    @Test
    void doitRefuserSansSecretDuCompteDeServiceAuCoffre() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur sansSecret = new AuthentificationAnnuaireLdapsAdaptateur(
                new SecretsAnnuaireAdaptateur(Map.of()), reglages(List.of(), Set.of(636), 1));

        // Act & Assert
        assertThatExceptionOfType(AnnuaireIndisponible.class).isThrownBy(() -> authentifier(sansSecret, "jtremblay", MOT_DE_PASSE));
    }

    @Test
    void doitBornerLesLiaisonsSimultanees() {
        // Arrange
        AuthentificationAnnuaireLdapsAdaptateur aucunPermis = adaptateur(ADMIN, List.of("127.0.0.0/8"), 0);

        // Act & Assert
        assertThatExceptionOfType(CapaciteDepassee.class).isThrownBy(() -> authentifier(aucunPermis, "jtremblay", MOT_DE_PASSE));
    }

    @Test
    void doitRetirerLeRoleALaConnexionSuivanteQuandLeGroupeEstRetireDansLAnnuaire() throws Exception {
        // Arrange
        AnnuaireMemoire memoire = new AnnuaireMemoire();
        IdentiteMemoire identite = new IdentiteMemoire();
        SecondFacteurMemoire facteurs = new SecondFacteurMemoire();
        CompteAnnuaireMemoire comptes = new CompteAnnuaireMemoire();
        HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-27T15:00:00Z"));
        ParametresAnnuaire parametres = ParametresAnnuaire.initiaux(TENANT);
        parametres.configurer(configuration(), true, new ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification(
                VersionAgregat.INITIALE, new ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur("admin"), horloge.maintenant()));
        memoire.enregistrer(parametres, VersionAgregat.INITIALE);
        memoire.ajouter(new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), TENANT, PlageReseau.lire("127.0.0.0/8"), "Local"));
        Role role = IdentiteFabrique.role(TENANT, "cuis", "inventaire.lire");
        identite.ajouter(role);
        memoire.ajouter(new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), TENANT,
                new NomDistinctif("CN=Cuisiniers,OU=Groupes,DC=demo,DC=local"), role.id()));
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, "jtremblay");
        identite.ajouter(utilisateur);
        OuvrirSessionAnnuaireGestionnaire ouverture = new OuvrirSessionAnnuaireGestionnaire(new OuvrirSessionAnnuaireGestionnaire.Donnees(
                memoire, identite, comptes, memoire, memoire), new OuvrirSessionAnnuaireGestionnaire.Services(
                new CodesLocatairesFixes().inscrire("essai", TENANT, true), adaptateur(), new HachageMotDePasseFactice(),
                new ConclureAuthentificationGestionnaire(new ConclureAuthentificationGestionnaire.Donnees(memoire, facteurs, facteurs),
                        new ConclureAuthentificationGestionnaire.Services(new GenerateurJetonReinitialisationFactice(),
                                new EmetteurSessionLocaleFactice(horloge, Duration.ofHours(8)), new ParametresSessionMemoire(), comptes,
                                horloge)), comptes, new ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail() {
                    @Override
                    public <T> T executer(Supplier<T> traitement) {
                        return traitement.get();
                    }
                }, horloge));
        OuvrirSessionAnnuaireCommande connexion = new OuvrirSessionAnnuaireCommande(new CodeOrganisation("essai"),
                new SujetUtilisateur("jtremblay"), new MotDePasse(MOT_DE_PASSE), AdresseReseau.lire("127.0.0.1"));
        IssueConnexionVue premiere = ouverture.traiter(connexion);
        membreDesCuisiniers(ModificationType.DELETE);

        // Act
        Throwable seconde = catchThrowable(() -> ouverture.traiter(connexion));

        // Assert
        membreDesCuisiniers(ModificationType.ADD);
        assertThat(premiere.session()).isPresent();
        assertThat(seconde).isInstanceOf(ConnexionRefusee.class);
        assertThat(memoire.rolesAnnuaire(TENANT, utilisateur.id())).isEmpty();
    }
}
