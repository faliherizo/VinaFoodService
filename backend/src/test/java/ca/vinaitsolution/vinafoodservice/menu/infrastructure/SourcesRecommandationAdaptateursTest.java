package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CompositionsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PortionsServiesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SurplusMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsComposeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SourcesRecommandationContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Couches anticorruption des recommandations vers le bottin et la production, sur PostgreSQL réel (RLS forcée), même contrat. */
class SourcesRecommandationAdaptateursTest extends IntegrationPostgres implements SourcesRecommandationContrat {

    @Autowired
    private CompositionsMenu compositions;

    @Autowired
    private SurplusMenu surplus;

    @Autowired
    private PortionsServiesMenu portions;

    private Jeu jeu;

    @BeforeEach
    void preparerLeJeu() {
        CoutJeuEssai essai = new CoutJeuEssai(proprietaire()).preparer();
        jeu = new Jeu(new LocataireId(essai.locataire), new SiteId(essai.site), new SiteId(essai.autreSite),
                new TypePlatId(essai.casserole), new Mets(new RecetteId(essai.saute), new RecetteId(essai.pouletCreme),
                new RecetteId(essai.pouding), new RecetteId(essai.crepes)), new Denrees(essai.poulet, essai.lait, essai.farine));
    }

    @Override
    public CompositionsMenu compositions() {
        return compositions;
    }

    @Override
    public SurplusMenu surplus() {
        return surplus;
    }

    @Override
    public PortionsServiesMenu portions() {
        return portions;
    }

    @Override
    public Jeu jeu() {
        return jeu;
    }

    @Override
    public UUID inscrireSurplus(SiteId site, RecetteId recette, LocalDate jour, LocalDate limite) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le)
                VALUES (:t, :id, :s, :jour, gen_random_uuid(), :r, 'Mets', 12, :limite, gen_random_uuid(), 'Chambre froide', 'essai',
                        now())
                """).param("t", jeu.locataire().valeur()).param("id", id).param("s", site.valeur()).param("jour", jour)
                .param("r", recette.valeur()).param("limite", limite).update();
        return id;
    }

    @Override
    public void servir(SiteId site, ServiceObserve observe) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", jeu.locataire().valeur()).param("s", site.valeur()).param("jour", observe.jour())
                .param("repas", observe.typeRepas().valeur()).param("r", observe.recette().valeur()).param("servie", observe.servies())
                .update();
    }

    @Test
    void doitTaireLesMetsDUnAutreTenant() {
        // Act
        Map<RecetteId, MetsComposeVue> composes = compositions.composes(new LocataireId(UUID.randomUUID()), Set.of(jeu.mets().saute()));

        // Assert
        assertThat(composes).isEmpty();
    }
}
