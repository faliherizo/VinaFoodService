package ca.vinaitsolution.vinafoodservice.configuration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.ProfilsCompositionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des profils du tableau de bord contre Spring Data JPA et PostgreSQL (VF-52) ; un indicateur retiré du code est ignoré à la
 * lecture et un profil devenu vide n'est plus servi ; RLS forcée sur les deux tables.
 */
class ProfilsCompositionRepositoryAdaptateurTest extends IntegrationPostgres implements ProfilsCompositionRepositoryContrat {

    @Autowired
    private ProfilsCompositionRepository profils;

    @Override
    public ProfilsCompositionRepository profils() {
        return profils;
    }

    @Override
    public LocataireId nouveauLocataire() {
        return new LocataireId(UUID.randomUUID());
    }

    @Test
    void doitIgnorerUnIndicateurRetireDuCodeEtUnProfilDevenuVide() {
        // Arrange
        LocataireId locataire = nouveauLocataire();
        ProfilComposition garde = ProfilsCompositionRepositoryContrat.profil(locataire, "Gardé", Set.of());
        ProfilComposition vide = ProfilsCompositionRepositoryContrat.profil(locataire, "Vidé", Set.of());
        profils.ajouter(garde);
        profils.ajouter(vide);
        proprietaire().sql("UPDATE configuration.profil_tableau SET indicateurs = CASE id WHEN :garde THEN '[\"RETIRE\", \"ALERTES\"]'::jsonb "
                        + "ELSE '[\"RETIRE\"]'::jsonb END WHERE locataire_id = :l")
                .param("garde", garde.id().valeur()).param("l", locataire.valeur()).update();

        // Act
        List<ProfilComposition> lus = profils.tous(locataire);

        // Assert
        assertThat(lus).singleElement().satisfies(lu -> assertThat(lu.contenu().indicateurs()).extracting(Enum::name)
                .containsExactly("ALERTES"));
        assertThat(profils.charger(locataire, vide.id())).isEmpty();
    }

    @Test
    void doitForcerLaSecuriteParLigneSurLesTablesDesProfils() {
        // Act
        List<Boolean> forcees = proprietaire().sql("""
                        SELECT relforcerowsecurity FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
                        WHERE n.nspname = 'configuration' AND c.relname IN ('profil_tableau', 'profil_tableau_role')""")
                .query(Boolean.class).list();

        // Assert
        assertThat(forcees).containsExactly(true, true);
    }
}
