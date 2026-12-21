package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.CanauxCourrielAvisContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des canaux courriel des avis contre Spring Data JPA et PostgreSQL (RLS forcée, privilèges) (VF-59). */
class CanauxCourrielAvisAdaptateurTest extends IntegrationPostgres implements CanauxCourrielAvisContrat {

    @Autowired
    private CanauxCourrielAvisRepository canaux;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public CanauxCourrielAvisRepository canaux() {
        return canaux;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Test
    void doitRefuserLaDestructionAuRoleApplicatif() {
        // Act
        List<Boolean> privileges = proprietaire().sql("""
                        SELECT has_table_privilege(:role, 'pilotage.canal_courriel_avis', 'DELETE')
                            OR has_table_privilege(:role, 'pilotage.parametres_courriels_avis', 'DELETE')""")
                .param("role", ROLE_APPLICATION).query(Boolean.class).list();

        // Assert
        assertThat(privileges).containsExactly(false);
    }

    @Test
    void doitRefuserUnConsentementSansLangueOuUnPlafondHorsBornesEnBase() {
        // Act
        boolean contraintes = proprietaire().sql("""
                        SELECT count(*) = 2 FROM pg_constraint WHERE conname IN ('canal_courriel_avis_consentement_ck',
                            'parametres_courriels_avis_plafond_ck')""").query(Boolean.class).single();

        // Assert
        assertThat(contraintes).isTrue();
    }
}
