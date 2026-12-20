package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EcranAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.UniteSeuil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Domaine des alertes métier (VF-14, EF-47) : catalogue des types, seuils, niveaux critiques, gravité, accusés, paramètres. */
class AlertesDomaineTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 5);
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur PILOTE = new Acteur("pilote");
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final UUID FARINE = UUID.randomUUID();
    private static final UUID CAMP = UUID.randomUUID();

    @ParameterizedTest
    @CsvSource({"5, 4, 4", "1, 10, 0", "1, 10, 11"})
    void doitRefuserDesBornesDeSeuilIncoherentes(int minimum, int maximum, int parDefaut) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new BornesSeuil(UniteSeuil.JOURS, minimum, maximum, parDefaut));
    }

    @Test
    void doitPublierLeCatalogueDesTypesEtLeursSeuilsParDefaut() {
        // Act
        List<ReglageAlerte> parDefaut = List.of(TypeAlerte.values()).stream().map(TypeAlerte::reglageParDefaut).toList();

        // Assert
        assertThat(parDefaut).extracting(ReglageAlerte::seuil).containsExactly(3, 1, 1, 20, 10, 7, 5);
        assertThat(parDefaut).allMatch(ReglageAlerte::estActif);
        assertThat(TypeAlerte.ECART.bornes().unite()).isEqualTo(UniteSeuil.POURCENTAGE);
        assertThat(TypeAlerte.BUDGET.bornes().unite()).isEqualTo(UniteSeuil.POURCENTAGE);
        assertThat(TypeAlerte.SURPLUS.bornes().admet(0)).isFalse();
        assertThat(TypeAlerte.SURPLUS.bornes().admet(10_000)).isTrue();
        assertThat(TypeAlerte.SURPLUS.bornes().admet(10_001)).isFalse();
        assertThat(TypeAlerte.parNom("DATE_LIMITE")).contains(TypeAlerte.DATE_LIMITE);
        assertThat(TypeAlerte.parNom("METEO")).isEmpty();
    }

    @Test
    void doitRefuserUnSeuilHorsDesBornesDuType() {
        // Act & Assert
        assertThatThrownBy(() -> new ReglageAlerte(TypeAlerte.UTILISER_EN_PRIORITE, true, 91)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code()).isEqualTo(ReglageAlerte.SEUIL_INVALIDE);
    }

    @ParameterizedTest
    @CsvSource({"-0.001", "1000000.001", "1.0001"})
    void doitRefuserUnNiveauCritiqueInvalide(String quantite) {
        // Act & Assert
        assertThatThrownBy(() -> new NiveauCritique(FARINE, Optional.empty(), new BigDecimal(quantite)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAppliquerUnNiveauSansSiteATousLesSites() {
        // Arrange
        NiveauCritique general = new NiveauCritique(FARINE, Optional.empty(), new BigDecimal("1000000"));
        NiveauCritique duCamp = new NiveauCritique(FARINE, Optional.of(CAMP), new BigDecimal("1.500"));

        // Act
        boolean generalAuCamp = general.vautPour(CAMP);

        // Assert
        assertThat(generalAuCamp).isTrue();
        assertThat(duCamp.vautPour(CAMP)).isTrue();
        assertThat(duCamp.vautPour(UUID.randomUUID())).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"2026-12-04, CRITIQUE", "2026-12-05, AVERTISSEMENT", "2026-12-06, AVERTISSEMENT", "2026-12-07, INFORMATION"})
    void doitGraduerSelonLEcheance(LocalDate echeance, GraviteAlerte attendue) {
        // Act
        GraviteAlerte gravite = PolitiqueGraviteAlertes.selonEcheance(echeance, AUJOURDHUI);

        // Assert
        assertThat(gravite).isEqualTo(attendue);
    }

    @ParameterizedTest
    @CsvSource({"9.9, ", "10, AVERTISSEMENT", "-19.9, AVERTISSEMENT", "-20, CRITIQUE", "35, CRITIQUE"})
    void doitGraduerUnEcartSelonLeSeuil(BigDecimal ecart, GraviteAlerte attendue) {
        // Act
        Optional<GraviteAlerte> gravite = PolitiqueGraviteAlertes.selonEcart(ecart, 10);

        // Assert
        assertThat(gravite).isEqualTo(Optional.ofNullable(attendue));
    }

    @ParameterizedTest
    @CsvSource({"20, CRITIQUE", "-1, CRITIQUE", "24, AVERTISSEMENT", "24.001, "})
    void doitGraduerUnStockSelonSonNiveauCritiqueEtSaMarge(BigDecimal stock, GraviteAlerte attendue) {
        // Act
        Optional<GraviteAlerte> gravite = PolitiqueGraviteAlertes.selonNiveau(stock, new BigDecimal("20"), 20);

        // Assert
        assertThat(gravite).isEqualTo(Optional.ofNullable(attendue));
    }

    @Test
    void doitComposerLaCleStableDUneAlerte() {
        // Arrange
        UUID lot = UUID.randomUUID();
        Alerte alerte = new Alerte(new Alerte.Constat(TypeAlerte.DATE_LIMITE, GraviteAlerte.CRITIQUE, "2026-12-04"), CAMP,
                new Alerte.Objet(NatureObjetAlerte.LOT, lot, "Lait 2 %"), Optional.of(AUJOURDHUI.minusDays(1)),
                List.of(new Alerte.Facteur("PEREMPTION", "2026-12-04")));

        // Act
        String cle = alerte.cle();

        // Assert
        assertThat(cle).isEqualTo("DATE_LIMITE:LOT:" + lot + ":2026-12-04");
        assertThat(alerte.type()).isEqualTo(TypeAlerte.DATE_LIMITE);
        assertThat(alerte.gravite()).isEqualTo(GraviteAlerte.CRITIQUE);
        assertThat(NatureObjetAlerte.LOT.ecran()).isEqualTo(EcranAlerte.LOTS);
        assertThat(NatureObjetAlerte.PERTES.ecran()).isEqualTo(EcranAlerte.RAPPORTS_PERTES);
    }

    @Test
    void doitRetirerDesAlertesActivesUneAlerteTraitee() {
        // Act
        boolean traiteeActive = EtatAlerte.TRAITEE.estActive();

        // Assert
        assertThat(traiteeActive).isFalse();
        assertThat(EtatAlerte.NOUVELLE.estActive()).isTrue();
        assertThat(EtatAlerte.VUE.estActive()).isTrue();
    }

    @Test
    void doitAccuserUneAlerteVueSansMotifEtNettoyerUnMotifBlanc() {
        // Act
        AccuseAlerte accuse = accuse(EtatAlerte.VUE, Optional.of("   "));

        // Assert
        assertThat(accuse.motif()).isEmpty();
        assertThat(accuse(EtatAlerte.TRAITEE, Optional.of("  Utilisé au dîner ")).motif()).contains("Utilisé au dîner");
    }

    @Test
    void doitRefuserUnAccuseNouveau() {
        // Act & Assert
        assertThatThrownBy(() -> accuse(EtatAlerte.NOUVELLE, Optional.empty())).isInstanceOf(ValidationEchouee.class)
                .hasFieldOrPropertyWithValue("erreurs", List.of(new ErreurChamp("etat", AccuseAlerte.ETAT_INVALIDE)));
    }

    @Test
    void doitRefuserUnTraitementSansMotif() {
        // Act & Assert
        assertThatThrownBy(() -> accuse(EtatAlerte.TRAITEE, Optional.empty())).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> accuse(EtatAlerte.VUE, Optional.of("x".repeat(AccuseAlerte.MOTIF_MAX + 1))))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDonnerLesReglagesParDefautAUnTenantSansParametres() {
        // Act
        ParametresAlertes parametres = ParametresAlertes.parDefaut(LOCATAIRE);

        // Assert
        assertThat(parametres.reglages()).containsExactly(List.of(TypeAlerte.values()).stream().map(TypeAlerte::reglageParDefaut)
                .toArray(ReglageAlerte[]::new));
        assertThat(parametres.niveaux()).isEmpty();
        assertThat(parametres.locataire()).isEqualTo(LOCATAIRE);
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(parametres.configuration()).isEqualTo(ParametresAlertes.Configuration.parDefaut());
    }

    @Test
    void doitPrefererLeNiveauDuSiteAuNiveauDeTousLesSites() {
        // Arrange
        UUID sucre = UUID.randomUUID();
        ParametresAlertes parametres = ParametresAlertes.parDefaut(LOCATAIRE);
        parametres.remplacer(ParametresAlertes.Configuration.saisie(List.of(new ReglageAlerte(TypeAlerte.ECART, false, 5)), List.of(
                new NiveauCritique(FARINE, Optional.of(CAMP), new BigDecimal("8")),
                new NiveauCritique(FARINE, Optional.empty(), new BigDecimal("20")),
                new NiveauCritique(sucre, Optional.of(UUID.randomUUID()), BigDecimal.ONE))), new Modification(VersionAgregat.INITIALE,
                PILOTE, LE));

        // Act
        Map<UUID, BigDecimal> auCamp = parametres.niveauxDuSite(CAMP);

        // Assert
        assertThat(auCamp).containsOnlyKeys(FARINE);
        assertThat(auCamp.get(FARINE)).isEqualByComparingTo("8");
        assertThat(parametres.niveauxDuSite(UUID.randomUUID()).get(FARINE)).isEqualByComparingTo("20");
        assertThat(parametres.reglage(TypeAlerte.ECART).estActif()).isFalse();
        assertThat(parametres.reglage(TypeAlerte.SURPLUS)).isEqualTo(TypeAlerte.SURPLUS.reglageParDefaut());
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserUneConfigurationAuTypeEnDouble() {
        // Arrange
        ReglageAlerte ecart = new ReglageAlerte(TypeAlerte.ECART, true, 5);

        // Act & Assert
        assertThatThrownBy(() -> ParametresAlertes.Configuration.saisie(List.of(ecart, ecart), List.of()))
                .isInstanceOf(ValidationEchouee.class).extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code())
                .isEqualTo(ParametresAlertes.TYPE_EN_DOUBLE);
    }

    @Test
    void doitRefuserUneConfigurationAuNiveauEnDouble() {
        // Arrange
        NiveauCritique niveau = new NiveauCritique(FARINE, Optional.empty(), BigDecimal.ONE);

        // Act & Assert
        assertThatThrownBy(() -> ParametresAlertes.Configuration.saisie(List.of(), List.of(niveau, niveau)))
                .isInstanceOf(ValidationEchouee.class).extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code())
                .isEqualTo(ParametresAlertes.NIVEAU_EN_DOUBLE);
    }

    @Test
    void doitRefuserUneConfigurationAuxNiveauxTropNombreux() {
        // Arrange
        List<NiveauCritique> niveaux = Collections.nCopies(ParametresAlertes.NIVEAUX_MAX + 1,
                new NiveauCritique(FARINE, Optional.empty(), BigDecimal.ONE));

        // Act & Assert
        assertThatThrownBy(() -> ParametresAlertes.Configuration.saisie(List.of(), niveaux)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs().getFirst().code())
                .isEqualTo(ParametresAlertes.NIVEAUX_TROP_NOMBREUX);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresAlertes parametres = ParametresAlertes.parDefaut(LOCATAIRE);

        // Act & Assert
        assertThatThrownBy(() -> parametres.remplacer(ParametresAlertes.Configuration.parDefaut(), new Modification(new VersionAgregat(3),
                PILOTE, LE))).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitNommerLesRefusEtLesPermissionsDesAlertes() {
        // Act
        String introuvable = new AlerteIntrouvable().code();

        // Assert
        assertThat(introuvable).isEqualTo("pilotage.alerte.introuvable");
        assertThat(new ParametresAlertesHorsPortee().code()).isEqualTo("pilotage.alertes.hors-portee");
        assertThat(PermissionPilotage.CONFIGURER_ALERTES.code()).isEqualTo("pilotage.alertes.configurer");
        assertThat(IndicateurPilotage.ALERTES.permissions()).containsExactly("inventaire.lire");
    }

    private static AccuseAlerte accuse(EtatAlerte etat, Optional<String> motif) {
        return new AccuseAlerte(UUID.randomUUID(), new AccuseAlerte.Cible("ECART:DENREE:x:1", CAMP), etat, motif, PILOTE, LE);
    }
}
