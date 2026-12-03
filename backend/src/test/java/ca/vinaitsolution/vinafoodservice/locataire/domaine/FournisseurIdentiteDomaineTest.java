package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueAdresseFournisseur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.AdressesFournisseur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ClientOidc;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.RevendicationSujet;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FournisseurFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Fournisseur d'identité d'un tenant (MT-12 a, règles 1, 4 et 6) : adresses publiques, sujet immuable, client public. */
class FournisseurIdentiteDomaineTest {

    private final PolitiqueAdresseFournisseur stricte = new PolitiqueAdresseFournisseur(false);

    @ParameterizedTest
    @ValueSource(strings = {"https://login.microsoftonline.com/11111111-aaaa-4aaa-8aaa-000000000001/v2.0", "https://idp.exemple.ca:8443/x"})
    void doitAdmettreUneAdressePublique(String adresse) {
        // Act
        String admise = stricte.verifier("emetteur", adresse);

        // Assert
        assertThat(admise).isEqualTo(adresse);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"http://idp.exemple.ca/", "https://127.0.0.1/", "https://[::1]/", "https://localhost/", "https://base/",
        "https://service.internal/", "https://x.localhost/", "https://imprimante.local/", "https://0x7f000001/", "https://2130706433/",
        "https://compte:secret@idp.exemple.ca/", "https://idp.exemple.ca/#x", "https://idp.exemple.ca/?x=1", "ftp://idp.exemple.ca/",
        "https:///sans-hote", "pas une adresse", "mailto:a@b.ca"})
    void doitRefuserUneAdresseDangereuse(String adresse) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> stricte.verifier("emetteur", adresse));
    }

    @Test
    void doitRefuserUneAdresseTropLongue() {
        // Arrange
        String longue = "https://idp.exemple.ca/" + "x".repeat(500);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> stricte.verifier("emetteur", longue));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:8126/x", "https://entra-bac-a-sable/x"})
    void doitAdmettreLeBacASableEnDeveloppement(String adresse) {
        // Act
        String admise = new PolitiqueAdresseFournisseur(true).verifier("emetteur", adresse);

        // Assert
        assertThat(admise).isEqualTo(adresse);
    }

    @Test
    void doitRefuserUnAutreSchemaMemeEnDeveloppement() {
        // Arrange
        PolitiqueAdresseFournisseur souple = new PolitiqueAdresseFournisseur(true);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> souple.verifier("emetteur", "ftp://localhost/x"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"oid", "sub"})
    void doitAdmettreUneRevendicationImmuable(String revendication) {
        // Act
        RevendicationSujet admise = new RevendicationSujet(revendication);

        // Assert
        assertThat(admise.valeur()).isEqualTo(revendication);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"email", "preferred_username", "upn", ""})
    void doitRefuserUneRevendicationModifiable(String revendication) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new RevendicationSujet(revendication));
    }

    static Stream<ThrowingCallable> clientsInvalides() {
        return Stream.of(() -> new ClientOidc(null, "a", "e"), () -> new ClientOidc("c c", "a", "e"), () -> new ClientOidc("c", "", "e"),
                () -> new ClientOidc("c", "a", "e\"e"), () -> new ClientOidc("c", "a", "e<e"));
    }

    @ParameterizedTest
    @MethodSource("clientsInvalides")
    void doitRefuserUnClientInvalide(ThrowingCallable creation) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(creation);
    }

    @Test
    void doitReunirLesPartiesDuFournisseur() {
        // Act
        FournisseurIdentite fournisseur = FournisseurFabrique.actif(new LocataireId(UUID.randomUUID()), "https://idp.exemple.ca/a");

        // Assert
        assertThat(fournisseur.reglage().estActif()).isTrue();
        assertThat(fournisseur.client()).isEqualTo(new ClientOidc("client", "api", "api://x/acces"));
        assertThat(fournisseur.adresses().emetteur()).isEqualTo("https://idp.exemple.ca/a");
    }

    static Stream<ThrowingCallable> partiesAbsentes() {
        FournisseurIdentite complet = FournisseurFabrique.actif(new LocataireId(UUID.randomUUID()), "https://idp.exemple.ca/a");
        return Stream.of(() -> new FournisseurIdentite(null, complet.adresses(), complet.client(), complet.reglage()),
                () -> new FournisseurIdentite(complet.locataire(), null, complet.client(), complet.reglage()),
                () -> new FournisseurIdentite(complet.locataire(), complet.adresses(), null, complet.reglage()),
                () -> new FournisseurIdentite(complet.locataire(), complet.adresses(), complet.client(), null),
                () -> new FournisseurIdentite.Reglage(null, true, false), () -> new AdressesFournisseur(null, "x"),
                () -> new AdressesFournisseur("x", null));
    }

    @ParameterizedTest
    @MethodSource("partiesAbsentes")
    void doitExigerChaquePartie(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
