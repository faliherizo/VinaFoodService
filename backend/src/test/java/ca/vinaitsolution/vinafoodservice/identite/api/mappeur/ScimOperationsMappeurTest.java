package ca.vinaitsolution.vinafoodservice.identite.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.identite.api.dto.ScimModificationDemande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Nature;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierGroupeProvisionneCommande.Operation;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ModifierUtilisateurProvisionneCommande.Changements;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Traduction des opérations SCIM {@code PATCH} (RFC 7644 §3.5.2) telles que les envoie Entra : noms et opérations sans égard à la
 * casse, booléens en texte, retrait d'un membre par filtre, retrait de tous les membres sans valeur.
 */
class ScimOperationsMappeurTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final UUID JEANNE = UUID.fromString("0f3c2b1a-0000-4000-8000-00000000d3a0");

    private static JsonNode json(String texte) {
        return JSON.readTree(texte);
    }

    private static ScimModificationDemande demande(ScimModificationDemande.Operation... operations) {
        return new ScimModificationDemande(List.of(operations));
    }

    private static ScimModificationDemande.Operation operation(String op, String chemin, String valeur) {
        return new ScimModificationDemande.Operation(op, chemin, valeur == null ? null : json(valeur));
    }

    @Test
    void doitCumulerLesChangementsDUnCompteAvecOuSansChemin() {
        // Arrange
        ScimModificationDemande modification = demande(operation("Replace", "active", "\"False\""),
                operation("add", null, "{\"userName\": \"jeanne.t\", \"DisplayName\": \"Jeanne T.\", \"title\": \"Chef\"}"));

        // Act
        Changements changements = ScimOperationsMappeur.changements(modification);

        // Assert
        assertThat(changements).isEqualTo(new Changements("jeanne.t", "Jeanne T.", false));
    }

    @Test
    void doitIgnorerUnRetraitEtUnAttributInconnuSurUnCompte() {
        // Arrange
        ScimModificationDemande modification = demande(operation("remove", "displayName", null),
                operation("replace", "title", "\"Chef\""));

        // Act
        Changements changements = ScimOperationsMappeur.changements(modification);

        // Assert
        assertThat(changements).isEqualTo(new Changements(null, null, null));
    }

    @ParameterizedTest
    @CsvSource({"true,true", "false,false", "\"TRUE\",true", "\" false \",false"})
    void doitLireUnEtatBooleenOuTexte(String valeur, boolean attendu) {
        // Act
        Changements changements = ScimOperationsMappeur.changements(demande(operation("replace", "active", valeur)));

        // Assert
        assertThat(changements.actif()).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"oui\"", "1", "null"})
    void doitRefuserUnEtatIllisible(String valeur) {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", "active", valeur));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("active"));
    }

    @Test
    void doitRefuserUnEtatAbsent() {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", "active", null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification));
    }

    @ParameterizedTest
    @ValueSource(strings = {"move", " "})
    void doitRefuserUneOperationInconnue(String op) {
        // Arrange
        ScimModificationDemande modification = demande(operation(op, "active", "true"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("op",
                        ScimOperationsMappeur.OPERATION_INVALIDE)));
    }

    @Test
    void doitRefuserUneOperationAbsente() {
        // Arrange
        ScimModificationDemande modification = demande(operation(null, "active", "true"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"texte\"", "[]"})
    void doitRefuserUneValeurSansCheminQuiNEstPasUnObjet(String valeur) {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", null, valeur));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification));
    }

    @Test
    void doitRefuserUneValeurSansCheminAbsente() {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", null, null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification));
    }

    @ParameterizedTest
    @ValueSource(strings = {"12", "null"})
    void doitRefuserUnNomQuiNEstPasUnTexte(String valeur) {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", "userName", valeur));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("value",
                        ScimOperationsMappeur.VALEUR_INVALIDE)));
    }

    @Test
    void doitRefuserUnNomAbsent() {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", "userName", null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.changements(modification));
    }

    @Test
    void doitTraiterUneDemandeSansOperation() {
        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(new ScimModificationDemande(null));

        // Assert
        assertThat(operations).isEmpty();
        assertThat(ScimOperationsMappeur.changements(new ScimModificationDemande(null))).isEqualTo(new Changements(null, null, null));
    }

    @Test
    void doitTraduireLesOperationsDeMembresDansLOrdre() {
        // Arrange
        String membres = "[{\"value\": \"" + JEANNE + "\"}]";
        ScimModificationDemande modification = demande(operation("Add", "members", membres), operation("remove", "Members", membres),
                operation("replace", "members", membres));

        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(modification);

        // Assert
        assertThat(operations).containsExactly(new Operation(Nature.AJOUTER_MEMBRES, List.of(JEANNE), null),
                new Operation(Nature.RETIRER_MEMBRES, List.of(JEANNE), null), new Operation(Nature.REMPLACER_MEMBRES, List.of(JEANNE), null));
    }

    @Test
    void doitRetirerUnMembreDesigneParFiltre() {
        // Arrange
        ScimModificationDemande modification = demande(operation("remove", " members[value eq \"" + JEANNE + "\"] ", null));

        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(modification);

        // Assert
        assertThat(operations).containsExactly(new Operation(Nature.RETIRER_MEMBRES, List.of(JEANNE), null));
    }

    @Test
    void doitIgnorerUnCheminFiltreHorsRetrait() {
        // Arrange
        ScimModificationDemande modification = demande(operation("add", "members[value eq \"" + JEANNE + "\"]", "\"x\""));

        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(modification);

        // Assert
        assertThat(operations).isEmpty();
    }

    @Test
    void doitRetirerTousLesMembresSansValeur() {
        // Arrange
        ScimModificationDemande modification = demande(operation("remove", "members", null), operation("remove", "members", "null"));

        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(modification);

        // Assert
        assertThat(operations).containsOnly(new Operation(Nature.REMPLACER_MEMBRES, List.of(), null)).hasSize(2);
    }

    @Test
    void doitAjouterAucunMembreSansValeur() {
        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(demande(operation("add", "members", null)));

        // Assert
        assertThat(operations).containsExactly(new Operation(Nature.AJOUTER_MEMBRES, List.of(), null));
    }

    @Test
    void doitRenommerEtChangerLIdentifiantExterneSansChemin() {
        // Arrange
        ScimModificationDemande modification = demande(operation("replace", null, "{\"displayName\": \"Chefs\", \"externalId\": \"g-1\", "
                + "\"title\": \"x\"}"), operation("remove", "externalId", null));

        // Act
        List<Operation> operations = ScimOperationsMappeur.operationsGroupe(modification);

        // Assert
        assertThat(operations).containsExactly(new Operation(Nature.RENOMMER, List.of(), "Chefs"),
                new Operation(Nature.CHANGER_IDENTIFIANT_EXTERNE, List.of(), "g-1"),
                new Operation(Nature.CHANGER_IDENTIFIANT_EXTERNE, List.of(), null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"value\": \"x\"}", "[{\"value\": \"pas-un-uuid\"}]", "[{\"value\": 3}]", "[{}]"})
    void doitRefuserDesMembresIllisibles(String valeur) {
        // Arrange
        ScimModificationDemande modification = demande(operation("add", "members", valeur));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ScimOperationsMappeur.operationsGroupe(modification))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("members"));
    }
}
