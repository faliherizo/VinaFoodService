package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusReemployables;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusReemployableVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des surplus réemployables, lu par le menu pour proposer leur réemploi (VF-19, EF-48). */
class SurplusReemployablesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    @Autowired
    private SurplusReemployables reemployables;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID site = UUID.randomUUID();
    private final UUID recette = UUID.randomUUID();

    @BeforeEach
    void inscrireUnSurplus() {
        proprietaire().sql("INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, "
                        + "portions, utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le) VALUES (:locataire, gen_random_uuid(), "
                        + ":site, :jour, gen_random_uuid(), :recette, 'Soupe aux pois', 9, :limite, gen_random_uuid(), 'Chambre froide', "
                        + "'chef-demo', now())")
                .param("locataire", locataire.valeur()).param("site", site).param("jour", JOUR).param("recette", recette)
                .param("limite", JOUR.plusDays(2)).update();
    }

    @Test
    void doitPublierLesSurplusDuSiteAuJour() {
        // Act
        List<SurplusReemployableVue> vues = reemployables.reemployables(locataire, site.toString(), JOUR, 100);

        // Assert
        assertThat(vues).singleElement().satisfies(vue -> {
            assertThat(vue.siteId()).isEqualTo(site);
            assertThat(vue.recetteId()).isEqualTo(recette);
            assertThat(vue.nomMets()).isEqualTo("Soupe aux pois");
            assertThat(vue.portions()).isEqualByComparingTo(BigDecimal.valueOf(9));
            assertThat(vue.jour()).isEqualTo(JOUR);
            assertThat(vue.utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(2));
        });
    }

    @Test
    void doitTaireLesSurplusDUnSiteMalForme() {
        // Act
        List<SurplusReemployableVue> vues = reemployables.reemployables(locataire, "pas-un-uuid", JOUR, 100);

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    void doitTaireLesSurplusDUnAutreTenant() {
        // Act
        List<SurplusReemployableVue> vues = reemployables.reemployables(new LocataireId(UUID.randomUUID()), site.toString(), JOUR, 100);

        // Assert
        assertThat(vues).isEmpty();
    }
}
