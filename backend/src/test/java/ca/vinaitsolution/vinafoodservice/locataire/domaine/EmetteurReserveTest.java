package ca.vinaitsolution.vinafoodservice.locataire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueAdresseFournisseur;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * ADR 0039 : l'émetteur des sessions locales est un URN de la plateforme, qu'aucun fournisseur d'identité d'un tenant ne peut porter ;
 * la politique d'adresse (HTTPS, hôte public) le refuse, même au réseau interne admis du développement.
 */
class EmetteurReserveTest {

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void doitRefuserDInscrireLEmetteurReserveDesSessionsLocales(boolean estReseauInterneAdmis) {
        // Arrange
        PolitiqueAdresseFournisseur politique = new PolitiqueAdresseFournisseur(estReseauInterneAdmis);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> politique.verifier("emetteur", "urn:vinafood:session-locale"));
    }
}
