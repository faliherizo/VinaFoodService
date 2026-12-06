package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.PortionsServies;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesMets;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PortionServieVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat des sources de la popularité (VF-17, LSP), exécuté contre les doublures et contre les adaptateurs sur PostgreSQL :
 * portions servies du seul site, de la seule période et des seuls repas demandés ; type de plat des seuls mets actifs du tenant ;
 * paramètres versionnés, écrits sur la version lue.
 *
 * <p>Le jeu (préparé par chaque implémentation) : au jour {@code jour}, au dîner, « Sauté » 31 portions servies et « Pouding » 19 ;
 * au souper, « Sauté » 20 ; le lendemain au dîner, « Sauté » 10 ; le même jour sur un autre site, « Sauté » 99.
 */
public interface SourcesPopulariteContrat {

    /** Tenant, site, jour et repas du jeu. */
    record JeuSources(LocataireId locataire, SiteId site, LocalDate jour, TypeRepasId diner, TypeRepasId souper, Mets mets) {
    }

    /** Mets du jeu : deux actifs typés, un sans version active. */
    record Mets(RecetteId saute, TypePlatId casserole, RecetteId pouding, TypePlatId dessert, RecetteId sansVersionActive) {
    }

    ParametresPopulariteRepository parametres();

    PortionsServies portions();

    TypesMets types();

    JeuSources jeu();

    @Test
    default void doitRendreLesPortionsServiesDuSeulSiteAuJourDemande() {
        // Arrange
        JeuSources jeu = jeu();

        // Act
        List<PortionServieVue> servies = portions().servies(jeu.locataire(), new PortionsServies.Demande(jeu.site(), jeu.jour(),
                jeu.jour(), Set.of()));

        // Assert
        assertThat(servies).extracting(PortionServieVue::typeRepas, PortionServieVue::recette, portion -> portion.servies().intValue())
                .containsExactlyInAnyOrder(tuple(jeu.diner(), jeu.mets().saute(), 31), tuple(jeu.diner(), jeu.mets().pouding(), 19),
                        tuple(jeu.souper(), jeu.mets().saute(), 20));
    }

    @Test
    default void doitNeLireQueLesRepasDemandesParJour() {
        // Arrange
        JeuSources jeu = jeu();

        // Act
        List<PortionServieVue> servies = portions().servies(jeu.locataire(), new PortionsServies.Demande(jeu.site(), jeu.jour(),
                jeu.jour().plusDays(1), Set.of(jeu.diner())));

        // Assert
        assertThat(servies).extracting(PortionServieVue::jour).containsExactly(jeu.jour(), jeu.jour(), jeu.jour().plusDays(1));
        assertThat(servies.getLast().servies()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    default void doitNeRienRendreDUnAutreTenant() {
        // Arrange
        JeuSources jeu = jeu();

        // Act
        List<PortionServieVue> servies = portions().servies(new LocataireId(UUID.randomUUID()), new PortionsServies.Demande(jeu.site(),
                jeu.jour(), jeu.jour(), Set.of()));

        // Assert
        assertThat(servies).isEmpty();
    }

    @Test
    default void doitTyperLesSeulsMetsActifsDuTenant() {
        // Arrange
        JeuSources jeu = jeu();

        // Act
        Map<RecetteId, TypePlatId> types = types().types(jeu.locataire(), Set.of(jeu.mets().saute(), jeu.mets().pouding(),
                jeu.mets().sansVersionActive(), new RecetteId(UUID.randomUUID())));

        // Assert
        assertThat(types).containsExactlyInAnyOrderEntriesOf(Map.of(jeu.mets().saute(), jeu.mets().casserole(), jeu.mets().pouding(),
                jeu.mets().dessert()));
    }

    @Test
    default void doitNeRienTyperDUnAutreTenantNiSansMetsDemande() {
        // Arrange
        JeuSources jeu = jeu();

        // Act
        Map<RecetteId, TypePlatId> autre = types().types(new LocataireId(UUID.randomUUID()), Set.of(jeu.mets().saute()));

        // Assert
        assertThat(autre).isEmpty();
        assertThat(types().types(jeu.locataire(), Set.of())).isEmpty();
    }

    @Test
    default void doitNeRendreAucunParametreAvantLaPremiereEcriture() {
        // Act
        Optional<ParametresPopularite> lus = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitEcrireLesParametresPuisLesRemplacerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresPopularite.parDefaut(locataire), 90, 0), VersionAgregat.INITIALE);
        ParametresPopularite seconds = remplaces(parametres().charger(locataire).orElseThrow(), 120, 1);

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        ParametresPopularite relus = parametres().charger(locataire).orElseThrow();
        assertThat(relus.reglage()).isEqualTo(seconds.reglage());
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relus.revision().auteur()).contains(PrevisionFabrique.AUTEUR);
    }

    @Test
    default void doitRefuserUneSecondePremiereEcritureEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresPopularite.parDefaut(locataire), 90, 0), VersionAgregat.INITIALE);
        ParametresPopularite concurrents = remplaces(ParametresPopularite.parDefaut(locataire), 120, 0);

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
        assertThat(parametres().charger(locataire).orElseThrow().reglage().fenetre().valeur()).isEqualTo(90);
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresPopularite.parDefaut(locataire), 90, 0), VersionAgregat.INITIALE);
        parametres().enregistrer(remplaces(parametres().charger(locataire).orElseThrow(), 120, 1), new VersionAgregat(1));
        ParametresPopularite perimes = remplaces(parametres().charger(locataire).orElseThrow(), 60, 2);

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(perimes, new VersionAgregat(1)));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres().charger(locataire).orElseThrow().revision().version()).isEqualTo(new VersionAgregat(2));
    }

    private static ParametresPopularite remplaces(ParametresPopularite parametres, int fenetre, long versionLue) {
        parametres.remplacer(new ParametresPopularite.Reglage(CodeStrategiePopularite.PARTS_OBSERVEES, new FenetrePopularite(fenetre),
                        new EcartSaison(30), new MinimumPopularite(3)),
                new Modification(new VersionAgregat(versionLue), PrevisionFabrique.AUTEUR, Instant.parse("2026-11-10T15:00:00Z")));
        return parametres;
    }
}
