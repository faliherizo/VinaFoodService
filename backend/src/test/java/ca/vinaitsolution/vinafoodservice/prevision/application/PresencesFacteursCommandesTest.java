package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DeclarerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.EnregistrerPresenceReelleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresPrevisionCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RetirerFacteurCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DeclarerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.EnregistrerPresenceReelleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RemplacerParametresPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.RetirerFacteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.LireParametresPrevisionGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.service.VerificationsPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.FacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondFacteursAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeFacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.FacteursMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPrevisionMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PresencesReellesMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Saisie du réel, facteurs et paramètres de prévision sur doublures (VF-16, CA-1 à CA-4, CA-10). */
class PresencesFacteursCommandesTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final UUID CAMP = UUID.randomUUID();
    private static final UUID FERME = UUID.randomUUID();
    private static final SitesPrevision SITES = (tenant, site) -> site.valeur().equals(CAMP);
    private static final UUID DINER = UUID.randomUUID();
    private static final UUID DEJEUNER_RETIRE = UUID.randomUUID();
    private static final UUID ARRET = UUID.randomUUID();
    private static final UUID FEU = UUID.randomUUID();
    private static final Map<String, List<TypePrevisionVue>> DESIGNES = Map.of(
            TypesPrevision.ROLE_REPAS, List.of(type(DINER, true), type(DEJEUNER_RETIRE, false)),
            TypesPrevision.ROLE_TRAVAUX, List.of(type(ARRET, true)),
            TypesPrevision.ROLE_EVENEMENT, List.of(type(FEU, true)));
    private static final TypesPrevision TYPES = (tenant, role) -> Optional.ofNullable(DESIGNES.get(role));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-11-15T15:00:00Z"));
    private final PresencesReellesMemoire presences = new PresencesReellesMemoire();
    private final FacteursMemoire facteurs = new FacteursMemoire();
    private final ParametresPrevisionMemoire parametres = new ParametresPrevisionMemoire();

    private static TypePrevisionVue type(UUID id, boolean estEnVigueur) {
        return new TypePrevisionVue(id, "T-" + id.toString().substring(0, 4), Map.of("fr-CA", "Type"), estEnVigueur);
    }

    private EnregistrerPresenceReelleGestionnaire saisie(PorteeUtilisateur portee) {
        return new EnregistrerPresenceReelleGestionnaire(presences, new VerificationsPrevision(SITES, TYPES, portee), horloge,
                UUID::randomUUID);
    }

    private DeclarerFacteurGestionnaire declaration(PorteeUtilisateur portee) {
        return new DeclarerFacteurGestionnaire(facteurs, new VerificationsPrevision(SITES, TYPES, portee), UUID::randomUUID);
    }

    private EnregistrerPresenceReelleCommande presence(Optional<UUID> site, String jour, UUID type, Integer nombre) {
        return new EnregistrerPresenceReelleCommande(locataire, new EnregistrerPresenceReelleCommande.Saisie(site,
                Optional.ofNullable(jour).map(LocalDate::parse), Optional.ofNullable(type), nombre), PrevisionFabrique.AUTEUR);
    }

    private DeclarerFacteurCommande facteur(String nature, UUID type, String du, String au) {
        return new DeclarerFacteurCommande(locataire, new DeclarerFacteurCommande.Declaration(Optional.of(CAMP),
                new DeclarerFacteurCommande.Type(nature, Optional.ofNullable(type)), Optional.ofNullable(du).map(LocalDate::parse),
                Optional.ofNullable(au).map(LocalDate::parse), -40, "Arrêt planifié de l'usine"));
    }

    private static List<String> champs(Throwable erreur) {
        return assertThat(erreur).asInstanceOf(InstanceOfAssertFactories.type(ValidationEchouee.class)).actual().erreurs().stream()
                .map(ErreurChamp::champ).toList();
    }

    @Test
    void doitEnregistrerLaPresenceReelleDUnRepasAvecSonAuteur() {
        // Act
        saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(CAMP), "2026-11-14", DINER, 140));

        // Assert
        assertThat(presences.duSite(locataire, new SiteId(CAMP), LocalDate.parse("2026-11-14"), LocalDate.parse("2026-11-14")))
                .singleElement().satisfies(lue -> {
                    assertThat(lue.nombre().valeur()).isEqualTo(140);
                    assertThat(lue.saisie()).isEqualTo(new PresenceReelle.Saisie(PrevisionFabrique.AUTEUR, horloge.maintenant()));
                });
    }

    @Test
    void doitCorrigerLaSaisieDuMemeRepasEnConservantSonIdentifiant() {
        // Arrange
        saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(CAMP), "2026-11-14", DINER, 140));
        UUID premier = presences.duSite(locataire, new SiteId(CAMP), LocalDate.parse("2026-11-14"), LocalDate.parse("2026-11-14"))
                .getFirst().id().valeur();

        // Act
        saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(CAMP), "2026-11-14", DINER, 152));

        // Assert
        assertThat(presences.duSite(locataire, new SiteId(CAMP), LocalDate.parse("2026-11-14"), LocalDate.parse("2026-11-14")))
                .singleElement().satisfies(lue -> {
                    assertThat(lue.id().valeur()).isEqualTo(premier);
                    assertThat(lue.nombre().valeur()).isEqualTo(152);
                });
    }

    @Test
    void doitRapporterEnsembleTousLesChampsInvalidesDUneSaisie() {
        // Act
        Throwable erreur = catchThrowable(() -> saisie(TOUT_LE_TENANT).traiter(presence(Optional.empty(), null, null, -1)));

        // Assert
        assertThat(champs(erreur)).containsExactly("siteId", "jour", "typeRepasId", "nombre");
    }

    @ParameterizedTest
    @CsvSource({"2026-11-16, prevision.presence.jour-futur", "2026-08-16, prevision.presence.jour-trop-ancien"})
    void doitRefuserUnJourHorsDeLaFenetreDeSaisie(String jour, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(CAMP), jour, DINER, 140)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", code));
    }

    @Test
    void doitAccepterUnJourQuatreVingtDixJoursEnArriere() {
        // Act
        saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(CAMP), "2026-08-17", DINER, 140));

        // Assert
        assertThat(presences.duSite(locataire, new SiteId(CAMP), LocalDate.parse("2026-08-17"), LocalDate.parse("2026-08-17")))
                .hasSize(1);
    }

    @Test
    void doitTraiterUnSiteHorsPorteeCommeInconnu() {
        // Act
        Throwable erreur = catchThrowable(() -> saisie(AUCUN_SITE).traiter(presence(Optional.of(CAMP), "2026-11-14", DINER, 1)));

        // Assert
        assertThat(champs(erreur)).containsExactly("siteId");
    }

    @Test
    void doitTraiterUnSiteFermeCommeInconnu() {
        // Act
        Throwable erreur = catchThrowable(() -> saisie(TOUT_LE_TENANT).traiter(presence(Optional.of(FERME), "2026-11-14", DINER, 1)));

        // Assert
        assertThat(champs(erreur)).containsExactly("siteId");
    }

    @Test
    void doitRefuserUnTypeDeRepasRetire() {
        // Act
        Throwable erreur = catchThrowable(() -> saisie(TOUT_LE_TENANT).traiter(
                presence(Optional.of(CAMP), "2026-11-14", DEJEUNER_RETIRE, 40)));

        // Assert
        assertThat(champs(erreur)).containsExactly("typeRepasId");
    }

    @Test
    void doitDeclarerUnFacteurDeTravauxSurUnSiteDeSaPortee() {
        // Act
        FacteurId id = declaration(TOUT_LE_TENANT).traiter(facteur("TRAVAUX", ARRET, "2026-11-22", "2026-11-24"));

        // Assert
        assertThat(facteurs.charger(locataire, id)).get().satisfies(declare -> {
            assertThat(declare.nature()).isEqualTo(new FacteurPrevision.Nature(NatureFacteur.TRAVAUX,
                    new TypeFacteurId(ARRET)));
            assertThat(declare.effet().valeur()).isEqualTo(-40);
            assertThat(declare.couvre(LocalDate.parse("2026-11-24"))).isTrue();
        });
    }

    @Test
    void doitRapporterEnsembleTousLesChampsInvalidesDUnFacteur() {
        // Arrange
        DeclarerFacteurCommande invalide = new DeclarerFacteurCommande(locataire, new DeclarerFacteurCommande.Declaration(
                Optional.empty(), new DeclarerFacteurCommande.Type("METEO", Optional.empty()), Optional.empty(), Optional.empty(), 300,
                "x"));

        // Act
        Throwable erreur = catchThrowable(() -> declaration(TOUT_LE_TENANT).traiter(invalide));

        // Assert
        assertThat(champs(erreur)).containsExactly("siteId", "nature", "du", "au", "effetPourcentage", "description");
    }

    @Test
    void doitRefuserUnTypeQuiNAppartientPasAuCatalogueDeLaNature() {
        // Act
        Throwable erreur = catchThrowable(() -> declaration(TOUT_LE_TENANT).traiter(facteur("EVENEMENT", ARRET, "2026-11-22",
                "2026-11-24")));

        // Assert
        assertThat(champs(erreur)).containsExactly("typeId");
    }

    @Test
    void doitRefuserUnePeriodeQuiFinitAvantDeCommencer() {
        // Act
        Throwable erreur = catchThrowable(() -> declaration(TOUT_LE_TENANT).traiter(facteur("TRAVAUX", ARRET, "2026-11-24",
                "2026-11-22")));

        // Assert
        assertThat(champs(erreur)).containsExactly("au");
    }

    @Test
    void doitRefuserUnFacteurAuDelaDuPlafondDuTenant() {
        // Arrange
        LongStream.range(0, FacteurRepository.LIMITE).forEach(rang -> facteurs.ajouter(PrevisionFabrique.facteur(
                locataire, new SiteId(CAMP), NatureFacteur.TRAVAUX, new PrevisionFabrique.Periode("2026-11-22", "2026-11-24", 5))));

        // Act & Assert
        assertThatExceptionOfType(PlafondFacteursAtteint.class).isThrownBy(() -> declaration(TOUT_LE_TENANT).traiter(
                facteur("TRAVAUX", ARRET, "2026-11-22", "2026-11-24")));
    }

    @Test
    void doitRetirerUnFacteurDeSaPortee() {
        // Arrange
        FacteurId id = declaration(TOUT_LE_TENANT).traiter(facteur("TRAVAUX", ARRET, "2026-11-22", "2026-11-24"));

        // Act
        new RetirerFacteurGestionnaire(facteurs, TOUT_LE_TENANT).traiter(new RetirerFacteurCommande(locataire, id));

        // Assert
        assertThat(facteurs.charger(locataire, id)).isEmpty();
    }

    @Test
    void doitTraiterUnFacteurHorsPorteeCommeIntrouvableSansLeRetirer() {
        // Arrange
        FacteurId id = declaration(TOUT_LE_TENANT).traiter(facteur("TRAVAUX", ARRET, "2026-11-22", "2026-11-24"));

        // Act
        Throwable erreur = catchThrowable(() -> new RetirerFacteurGestionnaire(facteurs, AUCUN_SITE)
                .traiter(new RetirerFacteurCommande(locataire, id)));

        // Assert
        assertThat(erreur).isInstanceOf(FacteurIntrouvable.class);
        assertThat(facteurs.charger(locataire, id)).isPresent();
    }

    @Test
    void doitTraiterUnFacteurInconnuCommeIntrouvable() {
        // Act & Assert
        assertThatExceptionOfType(FacteurIntrouvable.class).isThrownBy(() -> new RetirerFacteurGestionnaire(facteurs, TOUT_LE_TENANT)
                .traiter(new RetirerFacteurCommande(locataire, new FacteurId(UUID.randomUUID()))));
    }

    @Test
    void doitLireLesParametresParDefautALaVersionZero() {
        // Act
        ParametresPrevisionVue lus = new LireParametresPrevisionGestionnaire(parametres).traiter(
                new LireParametresPrevisionRequete(locataire));

        // Assert
        assertThat(lus).isEqualTo(new ParametresPrevisionVue("correction-ecarts", 28, 5, 0));
    }

    @Test
    void doitRemplacerLesParametresSurLaVersionLue() {
        // Arrange
        RemplacerParametresPrevisionGestionnaire remplacement = new RemplacerParametresPrevisionGestionnaire(parametres, horloge);
        remplacement.traiter(parametres(0, "contingents", 14, 3));

        // Act
        long version = remplacement.traiter(parametres(1, "correction-ecarts", 21, 4)).version();

        // Assert
        assertThat(version).isEqualTo(2);
        assertThat(new LireParametresPrevisionGestionnaire(parametres).traiter(new LireParametresPrevisionRequete(locataire)))
                .isEqualTo(new ParametresPrevisionVue("correction-ecarts", 21, 4, 2));
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepasseeSansRienEcrire() {
        // Arrange
        RemplacerParametresPrevisionGestionnaire remplacement = new RemplacerParametresPrevisionGestionnaire(parametres, horloge);
        remplacement.traiter(parametres(0, "contingents", 14, 3));

        // Act
        Throwable erreur = catchThrowable(() -> remplacement.traiter(parametres(0, "correction-ecarts", 21, 4)));

        // Assert
        assertThat(erreur).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
        assertThat(parametres.charger(locataire).orElseThrow().reglage().fenetre().valeur()).isEqualTo(14);
    }

    @Test
    void doitRapporterEnsembleTousLesChampsInvalidesDesParametres() {
        // Act
        Throwable erreur = catchThrowable(() -> new RemplacerParametresPrevisionGestionnaire(parametres, horloge)
                .traiter(parametres(0, "meteo", 5, 0)));

        // Assert
        assertThat(champs(erreur)).containsExactly("strategie", "fenetreJours", "minimumObservations");
    }

    @Test
    void doitRefuserUnMinimumSuperieurALaFenetre() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new RemplacerParametresPrevisionGestionnaire(parametres, horloge).traiter(parametres(0, "contingents", 7, 8)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("minimumObservations", "prevision.parametres.minimum-superieur-fenetre"));
    }

    private RemplacerParametresPrevisionCommande parametres(long versionLue, String strategie, Integer fenetre, Integer minimum) {
        return new RemplacerParametresPrevisionCommande(locataire, new VersionAgregat(versionLue),
                new RemplacerParametresPrevisionCommande.Reglage(strategie, fenetre, minimum), PrevisionFabrique.AUTEUR);
    }
}
