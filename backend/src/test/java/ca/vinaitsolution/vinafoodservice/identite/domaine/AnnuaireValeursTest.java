package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CertificatAutorite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UrlAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.support.CertificatsEssai;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur de l'annuaire et du réseau (VM-06, ADR 0045) : LDAPS seulement, noms, attribut, AC, adresses et plages CIDR. */
class AnnuaireValeursTest {

    @ParameterizedTest(name = "{0} → {1}:{2}")
    @CsvSource({"ldaps://annuaire.exemple.local, annuaire.exemple.local, 636", "LDAPS://ad.local:3269/, ad.local, 3269",
            "ldaps://10.1.2.3:1636, 10.1.2.3, 1636"})
    void doitLireUneAdresseLdaps(String texte, String hote, int port) {
        // Act
        UrlAnnuaire url = UrlAnnuaire.lire(texte);

        // Assert
        assertThat(url).isEqualTo(new UrlAnnuaire(hote, port));
        assertThat(url.texte()).isEqualTo("ldaps://" + hote + ":" + port);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"ldap://annuaire.exemple.local", "ldap://annuaire:389", "https://annuaire", "annuaire.exemple.local:636",
            "annuaire.exemple.local", "//annuaire.exemple.local:636"})
    void doitRefuserLdapEnClairEtToutAutreSchema(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> UrlAnnuaire.lire(texte))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement()
                        .satisfies(erreur -> assertThat(erreur.code()).isEqualTo(UrlAnnuaire.NON_CHIFFREE)));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"ldaps://annuaire/dc=demo", "ldaps://admin:secret@annuaire", "ldaps://annuaire?uid", "ldaps://annuaire#x",
            "ldaps:///", "ldaps://a b", " ", "ldaps:annuaire.exemple.local"})
    void doitRefuserUneAdresseLdapsPorteuseDAutreChoseQueLHote(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> UrlAnnuaire.lire(texte))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(UrlAnnuaire.INVALIDE));
    }

    @Test
    void doitRefuserUneAdresseTropLongue() {
        // Arrange
        String longue = "ldaps://" + "a".repeat(300);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> UrlAnnuaire.lire(longue));
    }

    @Test
    void doitRefuserUneAdresseAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> UrlAnnuaire.lire(null));
    }

    @ParameterizedTest(name = "port {0}")
    @ValueSource(ints = {0, 65_536})
    void doitRefuserUnPortHorsBornes(int port) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new UrlAnnuaire("hote", port));
    }

    @ParameterizedTest(name = "« {0} »")
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void doitExigerUnHote(String hote) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new UrlAnnuaire(hote, 636))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(UrlAnnuaire.INVALIDE));
    }

    @Test
    void doitComparerLesNomsDistinctifsSansEgardALaCasseNiAuxEspaces() {
        // Arrange
        NomDistinctif saisi = new NomDistinctif("  CN=Pharmaciens , OU=Groupes,DC=EXEMPLE ,DC=local ");

        // Act
        boolean memeNom = saisi.designeLeMeme(new NomDistinctif("cn=pharmaciens,ou=groupes,dc=exemple,dc=local"));

        // Assert
        assertThat(memeNom).isTrue();
        assertThat(saisi.valeur()).isEqualTo("CN=Pharmaciens , OU=Groupes,DC=EXEMPLE ,DC=local");
        assertThat(saisi.designeLeMeme(new NomDistinctif("cn=infirmieres,ou=groupes,dc=exemple,dc=local"))).isFalse();
        assertThat(new NomDistinctif("CN=Doe\\, John,OU=Personnel,DC=x").normalise()).isEqualTo("cn=doe\\, john,ou=personnel,dc=x");
    }

    @ParameterizedTest(name = "« {0} »")
    @NullAndEmptySource
    @ValueSource(strings = {"pharmaciens", "cn=", "=x", "cn=a,,dc=b", "cn=a\u0000", "cn=a=b"})
    void doitRefuserUnNomDistinctifMalForme(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NomDistinctif.lire("baseRecherche", texte))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().champ()).isEqualTo("baseRecherche"));
    }

    @Test
    void doitRefuserUnNomDistinctifTropLong() {
        // Arrange
        String long_ = "cn=" + "a".repeat(500);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new NomDistinctif(long_));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"*", "uid)(objectClass=*", "1uid", "", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void doitRefuserUnAttributQuiPourraitModifierLeFiltre(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AttributAnnuaire(texte));
    }

    @Test
    void doitAdmettreUnNomDAttributLdap() {
        // Act
        AttributAnnuaire attribut = new AttributAnnuaire("sAMAccountName");

        // Assert
        assertThat(attribut.valeur()).isEqualTo("sAMAccountName");
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AttributAnnuaire(null));
    }

    @Test
    void doitLireLeCertificatDeLAutoriteEtNeRienDivulguer() {
        // Act
        CertificatAutorite autorite = CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem());

        // Assert
        assertThat(autorite.certificats()).hasSize(1);
        assertThat(autorite.pem()).startsWith("-----BEGIN CERTIFICATE-----");
        assertThat(autorite).isEqualTo(CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()))
                .hasSameHashCodeAs(CertificatAutorite.lire(AnnuaireFabrique.AUTORITE.certificatPem()))
                .isNotEqualTo(AnnuaireFabrique.AUTORITE.certificatPem())
                .isNotEqualTo(CertificatAutorite.lire(CertificatsEssai.autorite("AC d'un autre établissement").certificatPem()));
        assertThat(autorite.toString()).isEqualTo("CertificatAutorite[1 certificat(s)]").doesNotContain("BEGIN");
    }

    @Test
    void doitRefuserUnCertificatQuiNEstPasCeluiDUneAutorite() {
        // Arrange
        String feuille = CertificatsEssai.serveur(AnnuaireFabrique.AUTORITE).certificatPem();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CertificatAutorite.lire(feuille));
    }

    @ParameterizedTest(name = "{index}")
    @NullAndEmptySource
    @ValueSource(strings = {"pas un certificat", "-----BEGIN CERTIFICATE-----\nAAAA\n-----END CERTIFICATE-----",
            "-----BEGIN CERTIFICATE-----\n-----END CERTIFICATE-----\n-----BEGIN PRIVATE KEY-----"})
    void doitRefuserUnTexteQuiNEstPasUnCertificat(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CertificatAutorite.lire(texte))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().champ()).isEqualTo(CertificatAutorite.CHAMP));
    }

    /** Enveloppe PKCS #7 {@code signedData} sans aucun certificat, sous un en-tête PEM de certificat : aucune AC à qui se fier. */
    @Test
    void doitRefuserUneEnveloppeSansAucunCertificat() {
        // Arrange
        String vide = "-----BEGIN CERTIFICATE-----\nMCMGCSqGSIb3DQEHAqAWMBQCAQExADALBgkqhkiG9w0BBwExAA==\n-----END CERTIFICATE-----\n";

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CertificatAutorite.lire(vide))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(CertificatAutorite.INVALIDE));
    }

    @Test
    void doitRefuserUnCertificatTropVolumineux() {
        // Arrange
        String volumineux = AnnuaireFabrique.AUTORITE.certificatPem() + " ".repeat(70_000);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CertificatAutorite.lire(volumineux));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"10.20.0.0/16, 10.20.255.7, true", "10.20.0.0/16, 10.21.0.1, false", "192.168.1.0/24, 192.168.1.200, true",
            "2001:db8::/32, 2001:db8:0:0:0:0:0:1, true", "2001:db8::/32, 10.20.0.1, false", "10.0.0.0/8, ::ffff:10.1.2.3, true",
            "127.0.0.1/32, 127.0.0.1, true", "::1/128, ::1, true"})
    void doitDireSiUneAdresseEstDansLaPlage(String notation, String adresse, boolean attendu) {
        // Act
        boolean contient = PlageReseau.lire(notation).contient(AdresseReseau.lire(adresse).orElseThrow());

        // Assert
        assertThat(contient).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"0.0.0.0/0, identite.reseau.plage-trop-large", "10.0.0.0/7, identite.reseau.plage-trop-large",
            "::/0, identite.reseau.plage-trop-large", "2000::/15, identite.reseau.plage-trop-large",
            "10.20.0.1/16, identite.reseau.plage-invalide", "10.20.0.0, identite.reseau.plage-invalide",
            "10.20.0.0/33, identite.reseau.plage-invalide", "reseau/16, identite.reseau.plage-invalide",
            "10.0.0.0/x, identite.reseau.plage-invalide", "10.0.0.0/16/2, identite.reseau.plage-invalide",
            "::1/129, identite.reseau.plage-invalide"})
    void doitRefuserUnePlageInvalideOuTropLarge(String notation, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseau.lire(notation))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(code));
    }

    @ParameterizedTest(name = "{0} privée : {1}")
    @CsvSource({"10.20.0.0/16, true", "127.0.0.0/16, true", "172.16.0.0/16, true", "172.31.0.0/16, true", "172.32.0.0/16, false",
            "192.168.10.0/24, true", "192.169.0.0/16, false", "203.0.113.0/24, false", "fc00:1::/48, true", "fd12:3456::/48, true",
            "2001:db8::/48, false", "::1/128, true", "::2/128, false", "::/64, false"})
    void doitDireSiUnePlageEstPrivee(String notation, boolean attendu) {
        // Act
        boolean estPrivee = PlageReseau.lire(notation).estPrivee();

        // Assert
        assertThat(estPrivee).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"203.0.113.0/24, identite.reseau.plage-publique", "10.0.0.0/8, identite.reseau.plage-interne-trop-large",
            "10.0.0.0/15, identite.reseau.plage-interne-trop-large", "fd00::/47, identite.reseau.plage-interne-trop-large",
            "2001:db8::/48, identite.reseau.plage-publique"})
    void doitRefuserDeDeclarerInterneUnePlagePubliqueOuTropLarge(String notation, String code) {
        // Arrange
        PlageReseau plage = PlageReseau.lire(notation);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseauInterne.declarable(plage))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement().satisfies(erreur -> {
                    assertThat(erreur.champ()).isEqualTo(PlageReseau.CHAMP);
                    assertThat(erreur.code()).isEqualTo(code);
                }));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"10.20.0.0/16", "192.168.1.0/24", "fd12:3456:789a::/48", "::1/128"})
    void doitAdmettreUnePlagePriveeAssezEtroite(String notation) {
        // Arrange
        PlageReseau plage = PlageReseau.lire(notation);

        // Act
        PlageReseau declaree = PlageReseauInterne.declarable(plage);

        // Assert
        assertThat(declaree).isEqualTo(plage);
        assertThat(declaree.prefixe()).isEqualTo(Integer.parseInt(notation.substring(notation.indexOf('/') + 1)));
    }

    @Test
    void doitNormaliserLaPlageEtLaComparerParValeur() {
        // Act
        PlageReseau plage = PlageReseau.lire(" 2001:DB8::/32 ");

        // Assert
        assertThat(plage.texte()).isEqualTo("2001:db8:0:0:0:0:0:0/32");
        assertThat(plage.toString()).isEqualTo(plage.texte());
        assertThat(plage).isEqualTo(PlageReseau.lire("2001:db8:0:0::/32")).hasSameHashCodeAs(PlageReseau.lire("2001:db8::/32"))
                .isNotEqualTo(PlageReseau.lire("2001:db8::/33")).isNotEqualTo(PlageReseau.lire("2001:db9::/32"))
                .isNotEqualTo(PlageReseau.lire("10.0.0.0/8")).isNotEqualTo("x");
        assertThat(PlageReseau.lireSiValable("0.0.0.0/0")).isEmpty();
        assertThat(PlageReseau.lireSiValable("10.0.0.0/8")).contains(PlageReseau.lire("10.0.0.0/8"));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseau.lire(null));
    }

    @Test
    void doitLireUneAdresseLitteraleSansJamaisResoudreDeNom() {
        // Act
        Optional<AdresseReseau> adresse = AdresseReseau.lire(" 192.0.2.10 ");

        // Assert
        assertThat(adresse.orElseThrow().texte()).isEqualTo("192.0.2.10");
        assertThat(adresse.orElseThrow().octets()).hasSize(4);
        assertThat(adresse.orElseThrow().toString()).isEqualTo("192.0.2.10");
        assertThat(adresse.orElseThrow()).isEqualTo(AdresseReseau.lire("192.0.2.10").orElseThrow())
                .hasSameHashCodeAs(AdresseReseau.lire("192.0.2.10").orElseThrow())
                .isNotEqualTo(AdresseReseau.lire("192.0.2.11").orElseThrow()).isNotEqualTo("192.0.2.10");
        assertThat(AdresseReseau.lire("localhost")).isEmpty();
        assertThat(AdresseReseau.lire(null)).isEmpty();
        assertThat(AdresseReseau.lire(" ")).isEmpty();
    }

    @Test
    void doitExigerUnIdentifiantDePlage() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PlageReseauId(null));
    }

    @Test
    void doitExigerUnIdentifiantDeCorrespondance() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new CorrespondanceGroupeId(null));
    }

    @ParameterizedTest(name = "{0} et {1} se recouvrent")
    @CsvSource({"10.40.0.0/16, 10.40.3.0/24", "10.40.3.0/24, 10.40.0.0/16", "10.0.0.0/8, 10.40.0.0/16", "127.0.0.0/8, 127.0.0.1/32",
        "::1/128, ::1/128", "fd00:ec2::/32, fd00:ec2::254/128"})
    void doitReconnaitreDeuxPlagesQuiSeRecouvrent(String une, String autre) {
        // Act
        boolean chevauche = PlageReseau.lire(une).chevauche(PlageReseau.lire(autre));

        // Assert
        assertThat(chevauche).isTrue();
    }

    @ParameterizedTest(name = "{0} et {1} sont disjointes")
    @CsvSource({"10.40.0.0/16, 10.41.0.0/16", "10.20.0.0/24, 10.20.1.0/24", "127.0.0.0/8, ::1/128", "10.40.0.0/16, 2001:db8::/32"})
    void doitReconnaitreDeuxPlagesDisjointes(String une, String autre) {
        // Act
        boolean chevauche = PlageReseau.lire(une).chevauche(PlageReseau.lire(autre));

        // Assert
        assertThat(chevauche).isFalse();
    }
}
