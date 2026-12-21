package ca.vinaitsolution.vinafoodservice.production.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusPublies;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des surplus de production, lu par l'inventaire pour leur congélation (VF-12, EF-44) et par les alertes (VF-34b). */
class SurplusPubliesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    @Autowired
    private SurplusPublies publies;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID site = UUID.randomUUID();
    private final UUID surplus = UUID.randomUUID();

    @BeforeEach
    void inscrireUnSurplus() {
        proprietaire().sql("INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, "
                        + "portions, utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le) VALUES (:locataire, :id, :site, :jour, "
                        + ":repas, :recette, 'Soupe aux pois', 9, :limite, :lieu, 'Chambre froide', 'chef-demo', now())")
                .param("locataire", locataire.valeur()).param("id", surplus).param("site", site).param("jour", JOUR)
                .param("repas", UUID.randomUUID()).param("recette", UUID.randomUUID()).param("limite", JOUR.plusDays(2))
                .param("lieu", UUID.randomUUID()).update();
    }

    @Test
    void doitPublierUnSurplusDuTenant() {
        // Act
        Optional<SurplusPublieVue> publie = publies.surplus(locataire, surplus.toString());

        // Assert
        assertThat(publie).hasValueSatisfying(vue -> {
            assertThat(vue.siteId()).isEqualTo(site);
            assertThat(vue.nomMets()).isEqualTo("Soupe aux pois");
            assertThat(vue.portions()).isEqualByComparingTo(BigDecimal.valueOf(9));
            assertThat(vue.jour()).isEqualTo(JOUR);
            assertThat(vue.utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(2));
        });
    }

    @Test
    void doitTaireUnSurplusInconnuMalFormeOuDUnAutreTenant() {
        // Act
        Optional<SurplusPublieVue> autreTenant = publies.surplus(new LocataireId(UUID.randomUUID()), surplus.toString());

        // Assert
        assertThat(autreTenant).isEmpty();
        assertThat(publies.surplus(locataire, "pas-un-identifiant")).isEmpty();
        assertThat(publies.surplus(locataire, UUID.randomUUID().toString())).isEmpty();
    }

    @Test
    void doitListerLesSurplusEncoreUtilisablesDuSite() {
        // Act
        List<SurplusPublieVue> utilisables = publies.utilisables(locataire, site.toString(), JOUR.plusDays(1), 100);

        // Assert
        assertThat(utilisables).extracting(SurplusPublieVue::id).containsExactly(surplus);
        assertThat(publies.utilisables(locataire, site.toString(), JOUR.plusDays(3), 100)).isEmpty();
        assertThat(publies.utilisables(locataire, "pas-un-site", JOUR, 100)).isEmpty();
    }

    @Test
    void doitListerEnUneLectureLesSurplusUtilisablesDeChaqueSiteSousLaBorneParSite() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        inscrire(chantier, JOUR.plusDays(3));
        inscrire(chantier, JOUR.plusDays(2));
        inscrire(UUID.randomUUID(), JOUR.plusDays(2));

        // Act
        Map<String, List<SurplusPublieVue>> utilisables = publies.utilisablesDesSites(locataire, Set.of(site.toString(),
                chantier.toString(), "pas-un-site"), JOUR.plusDays(1), 1);

        // Assert
        assertThat(utilisables).containsOnlyKeys(site.toString(), chantier.toString());
        assertThat(utilisables.get(site.toString())).extracting(SurplusPublieVue::id).containsExactly(surplus);
        assertThat(utilisables.get(chantier.toString())).singleElement()
                .satisfies(vue -> assertThat(vue.utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(2)));
    }

    @Test
    void doitClasserLesSurplusDUnSiteParDateLimiteEnIgnorantLesPerimesLesFutursEtLesAutresTenants() {
        // Arrange
        UUID chantier = UUID.randomUUID();
        inscrire(chantier, JOUR.plusDays(5));
        inscrire(chantier, JOUR.plusDays(3));
        inscrire(chantier, JOUR.plusDays(4));
        inscrire(chantier, JOUR);

        // Act
        Map<String, List<SurplusPublieVue>> utilisables = publies.utilisablesDesSites(locataire, Set.of(chantier.toString()),
                JOUR.plusDays(1), 2);

        // Assert
        assertThat(utilisables.get(chantier.toString())).extracting(SurplusPublieVue::utiliserAuPlusTard)
                .containsExactly(JOUR.plusDays(3), JOUR.plusDays(4));
        assertThat(utilisables.get(chantier.toString())).first().satisfies(vue -> {
            assertThat(vue.siteId()).isEqualTo(chantier);
            assertThat(vue.nomMets()).isEqualTo("Pâté chinois");
            assertThat(vue.portions()).isEqualTo(new Quantite(BigDecimal.valueOf(4)).valeur());
            assertThat(vue.jour()).isEqualTo(JOUR);
        });
        assertThat(publies.utilisablesDesSites(locataire, Set.of(chantier.toString()), JOUR.minusDays(1), 2)).isEmpty();
        assertThat(publies.utilisablesDesSites(new LocataireId(UUID.randomUUID()), Set.of(chantier.toString()), JOUR, 2)).isEmpty();
    }

    @Test
    void doitNeRienRendreSansSiteLisible() {
        // Act
        Map<String, List<SurplusPublieVue>> utilisables = publies.utilisablesDesSites(locataire, Set.of("pas-un-site"), JOUR, 100);

        // Assert
        assertThat(utilisables).isEmpty();
    }

    private void inscrire(UUID lieu, LocalDate limite) {
        proprietaire().sql("INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, "
                        + "portions, utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le) VALUES (:locataire, :id, :site, :jour, "
                        + ":repas, :recette, 'Pâté chinois', 4, :limite, :lieu, 'Chambre froide', 'chef-demo', now())")
                .param("locataire", locataire.valeur()).param("id", UUID.randomUUID()).param("site", lieu).param("jour", JOUR)
                .param("repas", UUID.randomUUID()).param("recette", UUID.randomUUID()).param("limite", limite)
                .param("lieu", UUID.randomUUID()).update();
    }
}
