package ca.vinaitsolution.vinafoodservice.prevision.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.CreerContingentCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.DefinirCeduleCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.CreerContingentGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire.DefinirCeduleGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.ContingentLecture;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerContingentsRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire.ListerContingentsGestionnaire;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.CeduleVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ContingentVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.ContingentIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondCedulesAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.PlafondContingentsAtteint;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ContingentRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contingents et cédules sur doublures (VF-07a, CA-1 à CA-3, CA-5). */
class CommandesPrevisionTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final UUID CAMP = UUID.randomUUID();
    private static final UUID FERME = UUID.randomUUID();
    private static final SitesPrevision SITES = (tenant, site) -> site.valeur().equals(CAMP);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ContingentRepositoryMemoire memoire = new ContingentRepositoryMemoire();
    private final CreerContingentGestionnaire creation = new CreerContingentGestionnaire(memoire, UUID::randomUUID);

    @Test
    void doitCreerUnContingent() {
        // Act
        ContingentId id = creation.traiter(new CreerContingentCommande(locataire, " Équipe A ", 120));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(contingent -> contingent.nom().valeur()).isEqualTo("Équipe A");
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDUnContingent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> creation.traiter(new CreerContingentCommande(locataire, "A", 0)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("nom", "effectif");
    }

    @Test
    void doitDefinirLaCeduleDUnContingentSurUnSiteOuvert() {
        // Arrange
        ContingentId contingent = creation.traiter(new CreerContingentCommande(locataire, "Équipe A", 120));

        // Act
        CeduleId id = cedules(TOUT_LE_TENANT).traiter(commande(contingent, Optional.of(CAMP), Optional.of(LocalDate.parse("2026-11-02"))));

        // Assert
        assertThat(memoire.desContingents(locataire, List.of(contingent))).extracting(Cedule::id).containsExactly(id);
    }

    @Test
    void doitRefuserUneCeduleDUnContingentInconnu() {
        // Arrange
        DefinirCeduleCommande commande = commande(new ContingentId(UUID.randomUUID()), Optional.of(CAMP), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ContingentIntrouvable.class).isThrownBy(() -> cedules(TOUT_LE_TENANT).traiter(commande));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDUneCedule() {
        // Arrange
        ContingentId contingent = creation.traiter(new CreerContingentCommande(locataire, "Équipe A", 120));
        DefinirCeduleCommande commande = new DefinirCeduleCommande(locataire, contingent,
                new DefinirCeduleCommande.Horaire(Optional.of(FERME), 0, 7, Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cedules(TOUT_LE_TENANT).traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", "prevision.cedule.site-inconnu"),
                        new ErreurChamp("joursPresents", "prevision.cedule.jours-presents-invalides"),
                        new ErreurChamp("premiereArrivee", "prevision.cedule.premiere-arrivee-requise"));
    }

    @Test
    void doitRefuserUneCeduleSansSite() {
        // Arrange
        ContingentId contingent = creation.traiter(new CreerContingentCommande(locataire, "Équipe A", 120));
        DefinirCeduleCommande commande = commande(contingent, Optional.empty(), Optional.of(LocalDate.parse("2026-11-02")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cedules(TOUT_LE_TENANT).traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("siteId");
    }

    @Test
    void doitRefuserUnSiteHorsDeLaPortee() {
        // Arrange
        ContingentId contingent = creation.traiter(new CreerContingentCommande(locataire, "Équipe A", 120));
        DefinirCeduleCommande commande = commande(contingent, Optional.of(CAMP), Optional.of(LocalDate.parse("2026-11-02")));
        DefinirCeduleGestionnaire horsPortee = cedules(permission -> Optional.of(Set.of(FERME)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> horsPortee.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", "prevision.cedule.site-inconnu"));
    }

    @Test
    void doitRefuserUnContingentAuDelaDuPlafondDuTenant() {
        // Arrange
        IntStream.range(0, ContingentRepository.LIMITE)
                .forEach(rang -> memoire.ajouter(PrevisionFabrique.contingent(locataire, "Équipe " + rang, 10)));
        CreerContingentCommande commande = new CreerContingentCommande(locataire, "Équipe de trop", 10);

        // Act & Assert
        assertThatExceptionOfType(PlafondContingentsAtteint.class).isThrownBy(() -> creation.traiter(commande));
    }

    @Test
    void doitAdmettreUnContingentSousLePlafondMalgreLesAutresTenants() {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());
        IntStream.range(0, ContingentRepository.LIMITE)
                .forEach(rang -> memoire.ajouter(PrevisionFabrique.contingent(autre, "Équipe " + rang, 10)));

        // Act
        ContingentId id = creation.traiter(new CreerContingentCommande(locataire, "Équipe A", 10));

        // Assert
        assertThat(memoire.charger(locataire, id)).isPresent();
    }

    @Test
    void doitRefuserUneCeduleAuDelaDuPlafondDuTenant() {
        // Arrange
        Contingent equipe = PrevisionFabrique.contingent(locataire, "Équipe A", 120);
        memoire.ajouter(equipe);
        SiteId camp = new SiteId(CAMP);
        LocalDate arrivee = LocalDate.parse("2020-01-06");
        IntStream.range(0, CeduleRepository.LIMITE)
                .forEach(rang -> memoire.ajouter(PrevisionFabrique.cedule(equipe, camp, "14-7", arrivee.plusDays(rang).toString())));
        DefinirCeduleCommande commande = commande(equipe.id(), Optional.of(CAMP), Optional.of(LocalDate.parse("2030-01-07")));

        // Act & Assert
        assertThatExceptionOfType(PlafondCedulesAtteint.class).isThrownBy(() -> cedules(TOUT_LE_TENANT).traiter(commande));
    }

    @Test
    void doitListerLesContingentsAvecLesSeulesCedulesDeLaPortee() {
        // Arrange
        UUID ailleurs = UUID.randomUUID();
        CeduleVue auCamp = new CeduleVue(UUID.randomUUID(), CAMP, 14, 7, LocalDate.parse("2026-11-02"));
        CeduleVue horsPortee = new CeduleVue(UUID.randomUUID(), ailleurs, 7, 7, LocalDate.parse("2026-11-02"));
        ContingentLecture lecture = tenant -> List.of(new ContingentVue(UUID.randomUUID(), "Équipe A", 120, List.of(auCamp, horsPortee)));
        ListerContingentsGestionnaire liste = new ListerContingentsGestionnaire(lecture, permission -> Optional.of(Set.of(CAMP)));

        // Act
        List<ContingentVue> contingents = liste.traiter(new ListerContingentsRequete(locataire));

        // Assert
        assertThat(contingents).singleElement().extracting(ContingentVue::cedules).isEqualTo(List.of(auCamp));
    }

    private DefinirCeduleGestionnaire cedules(PorteeUtilisateur portee) {
        return new DefinirCeduleGestionnaire(new DefinirCeduleGestionnaire.Depots(memoire, memoire), SITES, portee, UUID::randomUUID);
    }

    private DefinirCeduleCommande commande(ContingentId contingent, Optional<UUID> site, Optional<LocalDate> arrivee) {
        return new DefinirCeduleCommande(locataire, contingent, new DefinirCeduleCommande.Horaire(site, 14, 7, arrivee));
    }
}
