package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat du dépôt contre PostgreSQL, et ce que seule la base garantit (ADR 0113) : une version qui n'est pas un brouillon ne
 * change plus de contenu ni ses lignes, ne revient pas en arrière, et le rôle applicatif ne supprime ni recette ni version.
 */
class RecetteRepositoryAdaptateurTest extends IntegrationPostgres implements RecetteRepositoryContrat {

    @Autowired
    private RecetteRepository recettes;

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    private Recette active() {
        Recette recette = RecetteFabrique.nouvelle(new LocataireId(UUID.randomUUID()), new RecetteId(UUID.randomUUID()), "Poulet");
        recettes.ajouter(recette);
        Recette active = recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        recettes.mettreAJour(active, recette.revision().version());
        return active;
    }

    @Test
    void doitRefuserDeModifierLeContenuDUneVersionActive() {
        // Arrange
        Recette recette = active();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE recette.version_recette SET perte_cuisson = 20 WHERE recette_id = :id")
                .param("id", recette.id().valeur()).update()).hasMessageContaining("est immuable");
    }

    @Test
    void doitRefuserDeRamenerUneVersionActiveAuBrouillon() {
        // Arrange
        Recette recette = active();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE recette.version_recette SET etat = 'BROUILLON' WHERE recette_id = :id")
                .param("id", recette.id().valeur()).update()).hasMessageContaining("refusé");
    }

    @ParameterizedTest
    @ValueSource(strings = {"DELETE FROM recette.ingredient WHERE recette_id = :id",
            "UPDATE recette.etape SET texte = 'x' WHERE recette_id = :id",
            "INSERT INTO recette.ustensile_version SELECT locataire_id, id, 1, 2, gen_random_uuid(), 1 FROM recette.recette WHERE id = :id"})
    void doitRefuserDeToucherAuxLignesDUneVersionActive(String ecriture) {
        // Arrange
        Recette recette = active();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql(ecriture).param("id", recette.id().valeur()).update())
                .hasMessageContaining("immuables");
    }

    @ParameterizedTest
    @ValueSource(strings = {"DELETE FROM recette.substitut WHERE recette_id = :id",
            "UPDATE recette.substitut SET quantite = 9 WHERE recette_id = :id",
            "INSERT INTO recette.substitut SELECT locataire_id, recette_id, numero_version, rang, 3, gen_random_uuid(), 1, unite_id "
                    + "FROM recette.ingredient WHERE recette_id = :id AND rang = 1"})
    void doitRefuserDeToucherAuxSubstitutsDUneVersionActive(String ecriture) {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle(new LocataireId(UUID.randomUUID()), new RecetteId(UUID.randomUUID()), "Sauté");
        recettes.ajouter(recette);
        recettes.mettreAJour(recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1)), recette.revision().version());

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql(ecriture).param("id", recette.id().valeur()).update())
                .hasMessageContaining("immuables");
    }

    @Test
    void doitRefuserUnSubstitutSansIngredientALaValidation() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle(new LocataireId(UUID.randomUUID()), new RecetteId(UUID.randomUUID()), "Sauté");
        recettes.ajouter(recette);

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("INSERT INTO recette.substitut SELECT locataire_id, recette_id, numero, 1, 1, "
                + "gen_random_uuid(), 1, gen_random_uuid() FROM recette.version_recette WHERE recette_id = :id")
                .param("id", recette.id().valeur()).update()).hasMessageContaining("substitut_ingredient_fk");
    }

    @Test
    void doitRefuserDeuxVersionsActivesALaValidation() {
        // Arrange
        Recette recette = active();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("""
                INSERT INTO recette.version_recette (locataire_id, recette_id, numero, etat, portions_base, creee_le)
                SELECT locataire_id, id, 2, 'ACTIVE', 10, now() FROM recette.recette WHERE id = :id""")
                .param("id", recette.id().valeur()).update()).hasMessageContaining("version_active_ux");
    }

    @Test
    void doitRefuserAuRoleApplicatifDeSupprimerUneRecetteOuUneVersionOuDeChangerSaCle() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'recette.recette', 'DELETE')
                            OR has_table_privilege(:role, 'recette.version_recette', 'DELETE')
                            OR has_column_privilege(:role, 'recette.recette', 'locataire_id', 'UPDATE')
                            OR has_column_privilege(:role, 'recette.version_recette', 'numero', 'UPDATE')
                            OR has_column_privilege(:role, 'recette.version_recette', 'creee_le', 'UPDATE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }
}
