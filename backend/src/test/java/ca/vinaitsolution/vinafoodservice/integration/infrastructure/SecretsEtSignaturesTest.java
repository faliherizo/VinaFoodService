package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CoffreInjoignable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsLocalAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.organisation.adaptateur.FournisseursConnectablesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.proprietes.ProprietesEchanges;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur.SignaturesAvisAdaptateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Secrets des connecteurs (jamais rendus ni affichés), signature HMAC des avis (ADR 0158) et fournisseurs connectables lus de
 * l'organisation. Secrets FICTIFS.
 */
class SecretsEtSignaturesTest {

    private static final String SECRET = "secret-essai";
    private static final String HORODATAGE = "1796133600";
    private static final byte[] CORPS = "{\"numeroAvis\":\"ASN-1\"}".getBytes(StandardCharsets.UTF_8);

    private final Connecteur connecteur = EchangesFabrique.connecteur("demonstration", Capacite.AVIS);
    private final SecretsConnecteurs secrets = SecretsEssai.locaux(Map.of(cle(connecteur.locataire()), SECRET));
    private final SignaturesAvisAdaptateur signatures = new SignaturesAvisAdaptateur(secrets);
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z"));
    private final AtomicReference<String> auCoffre = new AtomicReference<>(SECRET);
    private final AtomicInteger lectures = new AtomicInteger();
    private final SignaturesAvisAdaptateur tournant = new SignaturesAvisAdaptateur(new SecretsConnecteurs((locataire, reference) -> {
        lectures.incrementAndGet();
        return VersionsSecret.seule(new ValeurSecrete(auCoffre.get()));
    }, horloge, SecretsEssai.REGLAGES));

    @Test
    void doitAuthentifierUneSignatureCalculeeAvecLeSecretDuConnecteur() {
        // Arrange
        String signature = signer(SECRET);

        // Act
        boolean authentique = signatures.estAuthentique(connecteur, HORODATAGE, signature, CORPS);

        // Assert
        assertThat(authentique).isTrue();
    }

    @Test
    void doitRefuserUneSignatureDUnAutreSecret() {
        // Arrange
        String signature = signer("autre-secret");

        // Act
        boolean authentique = signatures.estAuthentique(connecteur, HORODATAGE, signature, CORPS);

        // Assert
        assertThat(authentique).isFalse();
    }

    @Test
    void doitRefuserUneSignatureSansPrefixe() {
        // Arrange
        String signature = signer(SECRET).substring("sha256=".length());

        // Act
        boolean authentique = signatures.estAuthentique(connecteur, HORODATAGE, signature, CORPS);

        // Assert
        assertThat(authentique).isFalse();
    }

    @Test
    void doitRefuserToutAvisQuandLeCoffreNaPasLeSecret() {
        // Arrange
        SignaturesAvisAdaptateur sansSecret = new SignaturesAvisAdaptateur(SecretsEssai.locaux(Map.of()));

        // Act
        boolean authentique = sansSecret.estAuthentique(connecteur, HORODATAGE, signer(SECRET), CORPS);

        // Assert
        assertThat(authentique).isFalse();
    }

    @Test
    void doitRefuserToutAvisDUnConnecteurSansReferenceDeSecret() {
        // Arrange
        Connecteur.Parametres parametres = connecteur.parametres();
        Connecteur sansReference = new Connecteur(connecteur.locataire(), connecteur.fournisseur(), new Connecteur.Parametres(
                parametres.protocole(), parametres.adresse(), Optional.empty(), Set.of(Capacite.PRIX), parametres.frequence(), true),
                connecteur.revision());

        // Act
        boolean authentique = signatures.estAuthentique(sansReference, HORODATAGE, signer(SECRET), CORPS);

        // Assert
        assertThat(authentique).isFalse();
    }

    @Test
    void doitAccepterLaVersionPrecedentePendantLaRotation() {
        // Arrange
        SignaturesAvisAdaptateur pendantRotation = new SignaturesAvisAdaptateur(SecretsEssai.locaux(Map.of(cle(connecteur.locataire()),
                "secret-nouveau", cle(connecteur.locataire()) + "@precedente", SECRET)));

        // Act
        List<Boolean> authentiques = Stream.of(SECRET, "secret-nouveau")
                .map(secret -> pendantRotation.estAuthentique(connecteur, HORODATAGE, signer(secret), CORPS)).toList();

        // Assert
        assertThat(authentiques).containsExactly(true, true);
    }

    @Test
    void doitRefuserToutAvisQuandLeCoffreEstInjoignable() {
        // Arrange
        SignaturesAvisAdaptateur injoignable = new SignaturesAvisAdaptateur(new SecretsConnecteurs((locataire, reference) -> {
            throw new CoffreInjoignable();
        }, new HorlogeReglable(Instant.parse("2026-12-20T12:00:00Z")), SecretsEssai.REGLAGES));

        // Act
        boolean authentique = injoignable.estAuthentique(connecteur, HORODATAGE, signer(SECRET), CORPS);

        // Assert
        assertThat(authentique).isFalse();
    }

    @Test
    void doitRefuserLaNouvelleVersionLueTropTotApresUneLecture() {
        // Arrange
        tournant.estAuthentique(connecteur, HORODATAGE, signer(SECRET), CORPS);
        auCoffre.set("secret-tourne");

        // Act
        boolean authentique = tournant.estAuthentique(connecteur, HORODATAGE, signer("secret-tourne"), CORPS);

        // Assert
        assertThat(authentique).isFalse();
        assertThat(lectures).hasValue(1);
    }

    @Test
    void doitRelireLeCoffreApresUneSignatureRefuseeAuDelaiMinimal() {
        // Arrange
        tournant.estAuthentique(connecteur, HORODATAGE, signer(SECRET), CORPS);
        auCoffre.set("secret-tourne");
        horloge.avancer(Duration.ofSeconds(30));

        // Act
        boolean authentique = tournant.estAuthentique(connecteur, HORODATAGE, signer("secret-tourne"), CORPS);

        // Assert
        assertThat(authentique).isTrue();
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitRefuserUneSignatureInconnueMemeApresRelecture() {
        // Arrange
        tournant.estAuthentique(connecteur, HORODATAGE, signer(SECRET), CORPS);
        horloge.avancer(Duration.ofSeconds(30));

        // Act
        boolean authentique = tournant.estAuthentique(connecteur, HORODATAGE, signer("secret-inconnu"), CORPS);

        // Assert
        assertThat(authentique).isFalse();
        assertThat(lectures).hasValue(2);
    }

    @Test
    void doitMasquerLesSecretsDansToutAffichage() {
        // Arrange
        ProprietesEchanges proprietes = new ProprietesEchanges("{\"t/r\":\"" + SECRET + "\"}", true, null, null, 0, false, null);

        CoffreSecretsLocalAdaptateur coffre = new CoffreSecretsLocalAdaptateur(Map.of(cle(connecteur.locataire()), SECRET));
        secrets.versions(connecteur.locataire(), new ReferenceSecret("fournisseur-essai"));

        // Act
        String affichage = proprietes + " " + coffre + " " + secrets + " "
                + coffre.lire(connecteur.locataire(), new ReferenceSecret("fournisseur-essai"));

        // Assert
        assertThat(affichage).doesNotContain(SECRET).contains("secrets masqués").contains("1 secret(s)").contains("1 secret(s) gardé(s)")
                .contains("masquée");
    }

    @Test
    void doitAppliquerLesValeursParDefautDesProprietes() {
        // Act
        ProprietesEchanges proprietes = new ProprietesEchanges(null, false, null, null, -1, true, null);

        // Assert
        assertThat(proprietes.secrets()).isEmpty();
        assertThat(proprietes.delaiConnexion()).isEqualTo(Duration.ofSeconds(5));
        assertThat(proprietes.delaiReponse()).isEqualTo(Duration.ofSeconds(15));
        assertThat(proprietes.tailleReponse()).isEqualTo(1_048_576);
        assertThat(proprietes.intervalle()).isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void doitGarderLesValeursFourniesDesProprietes() {
        // Act
        ProprietesEchanges proprietes = new ProprietesEchanges(" {} ", true, Duration.ofSeconds(1), Duration.ofSeconds(2), 10, true,
                Duration.ofSeconds(3));

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesEchanges("{}", true, Duration.ofSeconds(1), Duration.ofSeconds(2), 10, true,
                Duration.ofSeconds(3)));
    }

    @Test
    void doitNeRetenirQueLesPartenairesFournisseurs() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();
        FournisseursConnectablesAdaptateur adaptateur = new FournisseursConnectablesAdaptateur(partenaires(List.of(
                new PartenaireVue(fournisseur, "DIST-1", "Distribution fictive", "FOURNISSEUR", Optional.empty()),
                new PartenaireVue(UUID.randomUUID(), "PREST-1", "Prestataire fictif", "PRESTATAIRE", Optional.empty()))));

        // Act
        List<FournisseurConnectableVue> fournisseurs = adaptateur.fournisseurs(connecteur.locataire());

        // Assert
        assertThat(fournisseurs).containsExactly(new FournisseurConnectableVue(fournisseur, "DIST-1", "Distribution fictive"));
        assertThat(adaptateur.fournisseur(connecteur.locataire(), new FournisseurId(fournisseur))).isPresent();
        assertThat(adaptateur.fournisseur(connecteur.locataire(), new FournisseurId(UUID.randomUUID()))).isEmpty();
    }

    /** Seule la liste des partenaires est lue par l'adaptateur. */
    private static PartenaireLecture partenaires(List<PartenaireVue> vues) {
        return (PartenaireLecture) Proxy.newProxyInstance(PartenaireLecture.class.getClassLoader(), new Class<?>[]{PartenaireLecture.class},
                (proxy, methode, arguments) -> vues);
    }

    private static String cle(LocataireId locataire) {
        return locataire.valeur() + "/fournisseur-essai";
    }

    private static String signer(String secret) {
        return "sha256=" + HexFormat.of().formatHex(SignaturesAvisAdaptateur.signer(secret, HORODATAGE, CORPS));
    }
}
