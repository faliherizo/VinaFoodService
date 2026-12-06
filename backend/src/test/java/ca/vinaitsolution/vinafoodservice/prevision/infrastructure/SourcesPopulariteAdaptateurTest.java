package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.SourcesPopulariteContrat;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.LecturePortionsTropVaste;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Sources de la popularité sur PostgreSQL réel (VF-17) : les portions servies lues par le port publié de la production (RLS forcée),
 * le type de plat des recettes actives lu par le port publié du bottin (jeu d'essai du coût de revient), les paramètres versionnés.
 */
class SourcesPopulariteAdaptateurTest extends IntegrationPostgres implements SourcesPopulariteContrat {

    @Autowired
    private ParametresPopulariteRepository parametres;

    @Autowired
    private PortionsServies portions;

    @Autowired
    private TypesMets types;

    private JeuSources jeu;

    @BeforeEach
    void preparerLeJeu() {
        CoutJeuEssai cout = new CoutJeuEssai(proprietaire()).preparer();
        jeu = new JeuSources(new LocataireId(cout.locataire), new SiteId(cout.site), LocalDate.of(2026, 11, 20),
                new TypeRepasId(UUID.randomUUID()), new TypeRepasId(UUID.randomUUID()), new Mets(new RecetteId(cout.saute),
                new TypePlatId(cout.casserole), new RecetteId(cout.pouding), new TypePlatId(cout.dessert), new RecetteId(cout.crepes)));
        servir(new Service(jeu.site().valeur(), jeu.jour(), jeu.diner(), cout.saute), 31);
        servir(new Service(jeu.site().valeur(), jeu.jour(), jeu.diner(), cout.pouding), 19);
        servir(new Service(jeu.site().valeur(), jeu.jour(), jeu.souper(), cout.saute), 20);
        servir(new Service(jeu.site().valeur(), jeu.jour().plusDays(1), jeu.diner(), cout.saute), 10);
        servir(new Service(cout.autreSite, jeu.jour(), jeu.diner(), cout.saute), 99);
        servir(new Service(jeu.site().valeur(), jeu.jour(), jeu.souper(), cout.pouding), null);
    }

    /** Mets planifié à un repas d'un jour d'un site. */
    private record Service(UUID site, LocalDate jour, TypeRepasId repas, UUID recette) {
    }

    private void servir(Service service, Integer servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", jeu.locataire().valeur()).param("s", service.site()).param("jour", service.jour())
                .param("repas", service.repas().valeur()).param("r", service.recette()).param("servie", servies).update();
    }

    @Override
    public ParametresPopulariteRepository parametres() {
        return parametres;
    }

    @Override
    public PortionsServies portions() {
        return portions;
    }

    @Override
    public TypesMets types() {
        return types;
    }

    @Override
    public JeuSources jeu() {
        return jeu;
    }

    @Test
    void doitRefuserUneLectureAuDelaDeLaBorneDeLaProduction() {
        // Arrange
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                SELECT :t, gen_random_uuid(), :s, DATE '2026-10-01', :repas, gen_random_uuid(), 'Mets', 1, 1, 1, 'essai', now()
                FROM generate_series(1, :lignes)
                """).param("t", jeu.locataire().valeur()).param("s", jeu.site().valeur()).param("repas", jeu.diner().valeur())
                .param("lignes", PortionsServiesPubliees.LIGNES_MAX + 1).update();
        PortionsServies.Demande demande = new PortionsServies.Demande(jeu.site(), LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1),
                Set.of());

        // Act & Assert
        assertThatExceptionOfType(LecturePortionsTropVaste.class).isThrownBy(() -> portions.servies(jeu.locataire(), demande))
                .satisfies(refus -> assertThat(refus.code()).isEqualTo(LecturePortionsTropVaste.CODE));
    }
}
