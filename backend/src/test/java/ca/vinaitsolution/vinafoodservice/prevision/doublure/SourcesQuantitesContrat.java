package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;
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

/**
 * Contrat des sources des quantités recommandées (VF-18, LSP), exécuté contre les doublures et contre les adaptateurs sur
 * PostgreSQL : mets du menu approuvé, mets actifs du bottin, surplus utilisables, paramètres versionnés.
 *
 * <p>Le jeu (préparé par chaque implémentation) : au jour {@code jour}, le menu approuvé du site sert au dîner le sauté puis le
 * poulet à la crème (ni la veille, ni à un autre repas). Surplus inscrits au site : sauté 4 portions laissées la veille au dîner
 * (limite dans 2 jours), sauté 3 portions laissées l'avant-veille au souper (limite le jour même), pouding 5 portions laissées par le
 * dîner du jour lui-même, pouding 2 portions de 3 jours (limite échue la veille), sauté 9 portions laissées le lendemain ; sur un
 * autre site, sauté 7 portions de la veille.
 */
public interface SourcesQuantitesContrat {

    /** Tenant, site, jour du menu, dîner et mets du jeu. */
    record JeuQuantites(LocataireId locataire, SiteId site, LocalDate jour, TypeRepasId diner, MetsJeu mets) {
    }

    /** Mets du jeu : trois actifs (deux casseroles, un dessert) et un sans version active. */
    record MetsJeu(RecetteId saute, RecetteId pouletCreme, TypePlatId casserole, RecetteId pouding, TypePlatId dessert,
                   RecetteId sansVersionActive) {
    }

    ParametresQuantitesRepository parametres();

    MetsOfferts menus();

    MetsConnus mets();

    SurplusUtilisables surplus();

    JeuQuantites jeu();

    private MetsOfferts.Repas repas(LocalDate jour, TypeRepasId type) {
        return new MetsOfferts.Repas(jeu().site().valeur(), jour, type.valeur());
    }

    @Test
    default void doitRendreLesMetsDuMenuApprouveDansLeurOrdre() {
        // Arrange
        JeuQuantites jeu = jeu();

        // Act
        List<UUID> offerts = menus().offerts(jeu.locataire(), repas(jeu.jour(), jeu.diner()));

        // Assert
        assertThat(offerts).containsExactly(jeu.mets().saute().valeur(), jeu.mets().pouletCreme().valeur());
    }

    @Test
    default void doitNeRienOffrirAUnRepasOuUnJourQueLeMenuNeSertPas() {
        // Arrange
        JeuQuantites jeu = jeu();

        // Act
        List<UUID> autreRepas = menus().offerts(jeu.locataire(), repas(jeu.jour(), new TypeRepasId(UUID.randomUUID())));

        // Assert
        assertThat(autreRepas).isEmpty();
        assertThat(menus().offerts(jeu.locataire(), repas(jeu.jour().minusDays(1), jeu.diner()))).isEmpty();
    }

    @Test
    default void doitNommerEtTyperLesSeulsMetsActifs() {
        // Arrange
        JeuQuantites jeu = jeu();
        Set<RecetteId> demandes = Set.of(jeu.mets().saute(), jeu.mets().pouding(), jeu.mets().sansVersionActive(),
                new RecetteId(UUID.randomUUID()));

        // Act
        Map<RecetteId, MetsConnuVue> connus = mets().mets(jeu.locataire(), demandes);

        // Assert
        assertThat(connus).containsOnly(Map.entry(jeu.mets().saute(), new MetsConnuVue("Sauté", jeu.mets().casserole())),
                Map.entry(jeu.mets().pouding(), new MetsConnuVue("Pouding", jeu.mets().dessert())));
    }

    @Test
    default void doitNeConnaitreAucunMetsDUnAutreTenant() {
        // Arrange
        JeuQuantites jeu = jeu();

        // Act
        Map<RecetteId, MetsConnuVue> connus = mets().mets(new LocataireId(UUID.randomUUID()), Set.of(jeu.mets().saute()));

        // Assert
        assertThat(connus).isEmpty();
    }

    @Test
    default void doitAdditionnerLesSeulsSurplusUtilisablesAuRepas() {
        // Arrange
        JeuQuantites jeu = jeu();
        SurplusUtilisables.Demande demande = new SurplusUtilisables.Demande(jeu.site(), jeu.jour(), jeu.diner(),
                Set.of(jeu.mets().saute(), jeu.mets().pouding()));

        // Act
        Map<RecetteId, BigDecimal> portions = surplus().portions(jeu.locataire(), demande);

        // Assert
        assertThat(portions).hasSize(1);
        assertThat(portions.get(jeu.mets().saute())).isEqualByComparingTo("7");
    }

    @Test
    default void doitTairLesSurplusDesMetsNonDemandes() {
        // Arrange
        JeuQuantites jeu = jeu();
        SurplusUtilisables.Demande demande = new SurplusUtilisables.Demande(jeu.site(), jeu.jour(), jeu.diner(),
                Set.of(jeu.mets().pouletCreme()));

        // Act
        Map<RecetteId, BigDecimal> portions = surplus().portions(jeu.locataire(), demande);

        // Assert
        assertThat(portions).isEmpty();
    }

    @Test
    default void doitRendreLesParametresEcritsSurLaVersionLue() {
        // Arrange
        JeuQuantites jeu = jeu();
        ParametresQuantites ecrits = ParametresQuantites.parDefaut(jeu.locataire());
        ecrits.remplacer(new ParametresQuantites.Reglage(CodeStrategieQuantites.PARTS_PREVUES, new FenetreQuantites(28),
                new MinimumQuantites(3), true), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:00:00Z")));

        // Act
        parametres().enregistrer(ecrits, VersionAgregat.INITIALE);

        // Assert
        Optional<ParametresQuantites> lus = parametres().charger(jeu.locataire());
        assertThat(lus).hasValueSatisfying(parametres -> {
            assertThat(parametres.reglage()).isEqualTo(ecrits.reglage());
            assertThat(parametres.revision().version().numero()).isEqualTo(1);
            assertThat(parametres.revision().auteur()).contains(PrevisionFabrique.AUTEUR);
        });
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepassee() {
        // Arrange
        JeuQuantites jeu = jeu();
        ParametresQuantites premiers = ParametresQuantites.parDefaut(jeu.locataire());
        premiers.remplacer(premiers.reglage(), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:00:00Z")));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresQuantites concurrents = ParametresQuantites.parDefaut(jeu.locataire());
        concurrents.remplacer(concurrents.reglage(), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T16:00:00Z")));

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitRemplacerLesParametresSurLaVersionCourante() {
        // Arrange
        JeuQuantites jeu = jeu();
        ParametresQuantites premiers = ParametresQuantites.parDefaut(jeu.locataire());
        premiers.remplacer(premiers.reglage(), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:00:00Z")));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresQuantites seconds = parametres().charger(jeu.locataire()).orElseThrow();
        VersionAgregat lue = seconds.revision().version();
        seconds.remplacer(new ParametresQuantites.Reglage(CodeStrategieQuantites.PARTS_PREVUES, new FenetreQuantites(90),
                new MinimumQuantites(10), true), new Modification(lue, PrevisionFabrique.AUTEUR, Instant.parse("2026-11-21T09:00:00Z")));

        // Act
        parametres().enregistrer(seconds, lue);

        // Assert
        assertThat(parametres().charger(jeu.locataire())).hasValueSatisfying(lus -> {
            assertThat(lus.reglage()).isEqualTo(seconds.reglage());
            assertThat(lus.revision().version().numero()).isEqualTo(2);
        });
    }

    @Test
    default void doitRefuserUneMiseAJourDeParametresJamaisEcrits() {
        // Arrange
        JeuQuantites jeu = jeu();
        VersionAgregat imaginee = VersionAgregat.INITIALE.suivante();
        ParametresQuantites parametres = ParametresQuantites.parDefaut(jeu.locataire());
        parametres.remplacer(parametres.reglage(), new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:00:00Z")));
        parametres.remplacer(parametres.reglage(), new Modification(imaginee, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:05:00Z")));

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(parametres, imaginee));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    default void doitNeRienRendreAvantLaPremiereEcriture() {
        // Act
        Optional<ParametresQuantites> lus = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus).isEmpty();
    }
}
