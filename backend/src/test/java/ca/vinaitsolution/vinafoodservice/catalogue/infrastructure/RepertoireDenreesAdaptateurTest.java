package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.RepertoireDenreesContrat;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.LectureDenreesTropVaste;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port publié des denrées (VF-04) contre PostgreSQL. */
class RepertoireDenreesAdaptateurTest extends IntegrationPostgres implements RepertoireDenreesContrat {

    @Autowired
    private DenreeRepository denrees;

    @Autowired
    private RepertoireDenrees repertoire;

    @Override
    public DenreeRepository denrees() {
        return denrees;
    }

    @Override
    public RepertoireDenrees repertoire() {
        return repertoire;
    }

    /** Au-delà de la borne, la liste d'exclusion échoue plutôt que d'être tronquée (une recette allergène passerait le filtre). */
    @Test
    void doitRefuserUneListeDeDenreesAllergenesAuDelaDeLaBorne() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID allergene = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par)
                SELECT :t, md5(:t::text || n)::uuid, 'B-' || n, 'Denrée ' || n, :t, :t, 'essai' FROM generate_series(0, :max) AS n
                """).param("t", locataire).param("max", RepertoireDenrees.IDENTIFIANTS_MAX).update();
        proprietaire().sql("""
                INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence)
                SELECT locataire_id, id, :a, 'TRACES' FROM catalogue.denree WHERE locataire_id = :t
                """).param("t", locataire).param("a", allergene).update();

        // Act & Assert
        assertThatExceptionOfType(LectureDenreesTropVaste.class)
                .isThrownBy(() -> repertoire.contenantAllergene(new LocataireId(locataire), allergene.toString()));
    }
}
