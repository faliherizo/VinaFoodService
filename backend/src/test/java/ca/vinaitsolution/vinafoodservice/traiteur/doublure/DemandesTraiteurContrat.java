package ca.vinaitsolution.vinafoodservice.traiteur.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.critere.CriteresDemandes;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ParametresTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ArticleProposeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.EtapeDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Moment;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.texte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports de persistance du traiteur, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface DemandesTraiteurContrat {

    Instant PLUS_TARD = MAINTENANT.plusSeconds(3600);
    Pagination PREMIERE = new Pagination(1, 20);

    DemandeTraiteurRepository demandes();

    ParametresTraiteurRepository parametres();

    DemandesLecture lecture();

    ParametresTraiteurLecture lectureParametres();

    @Test
    default void doitRelireUneDemandeDeposeeDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur deposee = DemandeTraiteur.deposer(TraiteurFabrique.identite(locataire, new SiteId(UUID.randomUUID())),
                new Besoin(new TypeTraiteurId(UUID.randomUUID()), new Moment(JOUR, LocalTime.of(11, 30)), 40, texte("Salle B"),
                        Optional.of(texte("Sans arachides")), Optional.of(texte("Anniversaire"))), MAINTENANT);

        // Act
        demandes().enregistrer(deposee);

        // Assert
        DemandeTraiteur relue = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        assertThat(relue.identite()).isEqualTo(deposee.identite());
        assertThat(relue.besoin()).isEqualTo(deposee.besoin());
        assertThat(relue.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(relue.etapes()).isEqualTo(deposee.etapes());
        assertThat(relue.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(relue.estNeuve()).isFalse();
        assertThat(demandes().charger(new LocataireId(UUID.randomUUID()), deposee.identite().id())).isEmpty();
    }

    @Test
    default void doitAjouterLesEtapesEtLaPropositionALAcceptation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur deposee = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demandes().enregistrer(deposee);
        DemandeTraiteur chargee = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        DemandeTraiteur.Acceptation acceptation = TraiteurFabrique.acceptation(TraiteurFabrique.mets(UUID.randomUUID(), "12.000"),
                TraiteurFabrique.denree(UUID.randomUUID(), "2.500", UUID.randomUUID()));
        chargee.demanderPrecision(texte("Combien d'enfants ?"), CHEF, MAINTENANT);
        chargee.modifier(TraiteurFabrique.besoin(deposee.besoin().type()), PLUS_TARD);
        chargee.accepter(acceptation, CHEF, PLUS_TARD, Optional.of(texte("Entendu")));

        // Act
        demandes().enregistrer(chargee);

        // Assert
        DemandeTraiteur relue = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        assertThat(relue.etat()).isEqualTo(EtatDemandeTraiteur.ACCEPTEE);
        assertThat(relue.acceptation()).contains(acceptation);
        assertThat(relue.etapes()).isEqualTo(chargee.etapes());
        assertThat(relue.message()).contains(texte("Entendu"));
        assertThat(relue.versionChargee()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    default void doitRefuserUneEcritureConcurrenteEnNommantLaDerniereEtape() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur deposee = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demandes().enregistrer(deposee);
        DemandeTraiteur parLeChef = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        DemandeTraiteur parLeResident = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        parLeChef.refuser(texte("Complet"), CHEF, PLUS_TARD);
        demandes().enregistrer(parLeChef);
        parLeResident.annuler(PLUS_TARD);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> demandes().enregistrer(parLeResident))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(CHEF.sujet()));
    }

    @Test
    default void doitListerLesDemandesDuDemandeurLesPlusRecentesDAbord() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = new SiteId(UUID.randomUUID());
        DemandeTraiteur ancienne = DemandeTraiteur.deposer(TraiteurFabrique.identite(locataire, site), TraiteurFabrique.besoin(),
                MAINTENANT);
        DemandeTraiteur recente = DemandeTraiteur.deposer(TraiteurFabrique.identite(locataire, site), TraiteurFabrique.besoin(),
                PLUS_TARD);
        DemandeTraiteur dAutrui = DemandeTraiteur.deposer(new DemandeTraiteur.Identite(new DemandeId(UUID.randomUUID()), locataire, site,
                new Acteur("autre-resident")), TraiteurFabrique.besoin(), PLUS_TARD);
        List.of(ancienne, recente, dAutrui).forEach(demandes()::enregistrer);

        // Act
        Page<DemandeResumeVue> page = lecture().duDemandeur(locataire, RESIDENT, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(recente.identite().id().valeur());
            assertThat(vue.siteId()).isEqualTo(site.valeur());
            assertThat(vue.etat()).isEqualTo("SOUMISE");
            assertThat(vue.message()).isEmpty();
            assertThat(vue.depot()).isEqualTo(new DemandeResumeVue.Depot(RESIDENT.sujet(), PLUS_TARD));
            assertThat(vue.besoin().lieu()).isEqualTo("Salle commune");
            assertThat(vue.besoin().personnes()).isEqualTo(12);
        });
        assertThat(lecture().duDemandeur(new LocataireId(UUID.randomUUID()), RESIDENT, PREMIERE).total()).isZero();
    }

    @Test
    default void doitListerLesDemandesDuSiteDansLesEtatsRetenusParMomentDuService() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = new SiteId(UUID.randomUUID());
        DemandeTraiteur tardive = DemandeTraiteur.deposer(TraiteurFabrique.identite(locataire, site), new Besoin(
                new TypeTraiteurId(UUID.randomUUID()), new Moment(JOUR, LocalTime.of(18, 0)), 5, texte("Salle A"), Optional.empty(),
                Optional.empty()), MAINTENANT);
        DemandeTraiteur matinale = DemandeTraiteur.deposer(TraiteurFabrique.identite(locataire, site), new Besoin(
                new TypeTraiteurId(UUID.randomUUID()), new Moment(JOUR, LocalTime.of(8, 0)), 5, texte("Salle A"), Optional.empty(),
                Optional.empty()), MAINTENANT);
        DemandeTraiteur refusee = TraiteurFabrique.demande(locataire, site);
        refusee.refuser(texte("Complet"), CHEF, PLUS_TARD);
        DemandeTraiteur ailleurs = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        List.of(tardive, matinale, refusee, ailleurs).forEach(demandes()::enregistrer);

        // Act
        Page<DemandeResumeVue> page = lecture().duSite(locataire, new CriteresDemandes(site, Set.of(EtatDemandeTraiteur.SOUMISE)),
                PREMIERE);

        // Assert
        assertThat(page.elements()).extracting(DemandeResumeVue::id).containsExactly(matinale.identite().id().valeur(),
                tardive.identite().id().valeur());
        assertThat(lecture().duSite(locataire, new CriteresDemandes(site, Set.of(EtatDemandeTraiteur.REFUSEE)), PREMIERE).elements())
                .singleElement().satisfies(vue -> assertThat(vue.message()).contains("Complet"));
    }

    @Test
    default void doitDetaillerLaPropositionLeCoutEtLHistorique() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        UUID recette = UUID.randomUUID();
        demande.accepter(TraiteurFabrique.acceptation(TraiteurFabrique.mets(recette, "18.000")), CHEF, PLUS_TARD, Optional.empty());
        demandes().enregistrer(demande);

        // Act
        Optional<DemandeDetailVue> detail = lecture().detail(locataire, demande.identite().id());

        // Assert
        assertThat(detail).hasValueSatisfying(vue -> {
            assertThat(vue.proposition()).containsExactly(new ArticleProposeVue("METS", recette, "Pouding", new BigDecimal("18.000"),
                    Optional.empty()));
            assertThat(vue.cout()).contains(new CoutEstimeVue(Optional.of(new BigDecimal("21.60")), false));
            assertThat(vue.historique()).containsExactly(new EtapeDemandeVue("SOUMISE", MAINTENANT, Optional.empty()),
                    new EtapeDemandeVue("ACCEPTEE", PLUS_TARD, Optional.empty()));
        });
        assertThat(lecture().detail(new LocataireId(UUID.randomUUID()), demande.identite().id())).isEmpty();
    }

    @Test
    default void doitDetaillerUneDemandeSoumiseSansPropositionNiCout() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        demandes().enregistrer(demande);

        // Act
        DemandeDetailVue detail = lecture().detail(locataire, demande.identite().id()).orElseThrow();

        // Assert
        assertThat(detail.proposition()).isEmpty();
        assertThat(detail.cout()).isEmpty();
    }

    @Test
    default void doitEnregistrerLesParametresSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresTraiteur parametres = ParametresTraiteur.parDefaut(locataire);
        parametres.remplacer(reglages(48), new Modification(VersionAgregat.INITIALE, CHEF, MAINTENANT));
        parametres().enregistrer(parametres, VersionAgregat.INITIALE);
        ParametresTraiteur relus = parametres().charger(locataire).orElseThrow();
        relus.remplacer(new ParametresTraiteur.Reglages(new DelaiMinimal(24), true), new Modification(new VersionAgregat(1), CHEF,
                PLUS_TARD));

        // Act
        parametres().enregistrer(relus, new VersionAgregat(1));

        // Assert
        assertThat(lectureParametres().parametres(locataire)).contains(new ParametresTraiteurVue(24, true, 2));
        assertThat(parametres().charger(locataire).orElseThrow().estAvisCourrielActif()).isTrue();
        assertThat(parametres().charger(locataire).orElseThrow().revision().auteur()).contains(CHEF);
        assertThat(lectureParametres().parametres(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRefuserDesParametresEcritsSurUneVersionPerimee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresTraiteur premiers = ParametresTraiteur.parDefaut(locataire);
        premiers.remplacer(reglages(48), new Modification(VersionAgregat.INITIALE, CHEF, MAINTENANT));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresTraiteur concurrents = ParametresTraiteur.parDefaut(locataire);
        concurrents.remplacer(reglages(12), new Modification(VersionAgregat.INITIALE, RESIDENT, PLUS_TARD));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(concurrents,
                VersionAgregat.INITIALE)).satisfies(refus -> assertThat(refus.sujetAuteur()).contains(CHEF.sujet()));
    }

    @Test
    default void doitRefuserUneMiseAJourDesParametresSurUneVersionPerimee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresTraiteur premiers = ParametresTraiteur.parDefaut(locataire);
        premiers.remplacer(reglages(48), new Modification(VersionAgregat.INITIALE, CHEF, MAINTENANT));
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresTraiteur relus = parametres().charger(locataire).orElseThrow();
        relus.remplacer(reglages(24), new Modification(new VersionAgregat(1), CHEF, PLUS_TARD));
        parametres().enregistrer(relus, new VersionAgregat(1));
        ParametresTraiteur perimes = new ParametresTraiteur(locataire, reglages(6), premiers.revision());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres().enregistrer(perimes,
                new VersionAgregat(1)));
    }

    @Test
    default void doitConserverLAdresseDAvisPuisLEffacerAuPassageAUnEtatFinal() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur deposee = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        deposee.definirAvis(Optional.of(new CourrielAvis("resident@exemple.ca")));
        demandes().enregistrer(deposee);
        DemandeTraiteur chargee = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        Optional<CourrielAvis> avantRefus = chargee.avis();
        Optional<String> lueParLeDemandeur = lecture().duDemandeur(locataire, RESIDENT, PREMIERE).elements().getFirst().courrielAvis();
        chargee.refuser(texte("Complet"), CHEF, PLUS_TARD);

        // Act
        demandes().enregistrer(chargee);

        // Assert
        assertThat(avantRefus).contains(new CourrielAvis("resident@exemple.ca"));
        assertThat(lueParLeDemandeur).contains("resident@exemple.ca");
        assertThat(demandes().charger(locataire, deposee.identite().id()).orElseThrow().avis()).isEmpty();
        assertThat(lecture().detail(locataire, deposee.identite().id()).orElseThrow().demande().courrielAvis()).isEmpty();
    }

    @Test
    default void doitRetirerLAdresseDAvisDUneDemandeEnCours() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        DemandeTraiteur deposee = TraiteurFabrique.demande(locataire, new SiteId(UUID.randomUUID()));
        deposee.definirAvis(Optional.of(new CourrielAvis("resident@exemple.ca")));
        demandes().enregistrer(deposee);
        DemandeTraiteur chargee = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        chargee.definirAvis(Optional.empty());

        // Act
        demandes().enregistrer(chargee);

        // Assert
        DemandeTraiteur relue = demandes().charger(locataire, deposee.identite().id()).orElseThrow();
        assertThat(relue.avis()).isEmpty();
        assertThat(relue.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(relue.versionChargee()).isEqualTo(new VersionAgregat(1));
    }

    private static ParametresTraiteur.Reglages reglages(int heures) {
        return new ParametresTraiteur.Reglages(new DelaiMinimal(heures), false);
    }
}
