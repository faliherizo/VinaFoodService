package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des connecteurs, de leur santé et des hôtes autorisés (VF-28), exécuté contre la doublure et contre PostgreSQL (LSP) : un
 * réglage se relit tel quel dans son tenant seulement, sur la version lue ; les tirages échus se réservent une fois ; le tableau de
 * bord porte la santé et la quarantaine du dernier tirage réussi.
 */
public interface ConnecteurRepositoryContrat {

    ConnecteurRepository connecteurs();

    ListeHotesAutorisesRepository hotes();

    ConnecteurLecture lecture();

    EchangeRepository journal();

    private static Connecteur planifie(LocataireId locataire, int heures) {
        Connecteur.Parametres parametres = new Connecteur.Parametres(new CodeProtocole("demonstration"), Optional.empty(),
                Optional.empty(), Set.of(Capacite.PRIX), new FrequenceTirage(heures), true);
        return Connecteur.regler(locataire, EchangesFabrique.fournisseur(), new Connecteur.Reglage(parametres, HotesAutorises.AUCUN),
                EchangesFabrique.modification(0));
    }

    @Test
    default void doitRelireUnConnecteurIdentique() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX, Capacite.AVIS);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act
        Optional<Connecteur> relu = connecteurs().charger(connecteur.locataire(), connecteur.fournisseur());

        // Assert
        assertThat(relu).contains(connecteur);
    }

    @Test
    default void doitTaireLeConnecteurDUnAutreTenant() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act
        Optional<Connecteur> relu = connecteurs().charger(EchangesFabrique.locataire(), connecteur.fournisseur());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRemplacerUnReglageSurLaVersionLue() {
        // Arrange
        Connecteur premier = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);
        connecteurs().enregistrer(premier, VersionAgregat.INITIALE);
        Connecteur second = Connecteur.regler(premier.locataire(), premier.fournisseur(),
                new Connecteur.Reglage(EchangesFabrique.parametres("rest-json", Set.of(Capacite.BONS)), EchangesFabrique.hotes()),
                EchangesFabrique.modification(1));

        // Act
        connecteurs().enregistrer(second, new VersionAgregat(1));

        // Assert
        assertThat(connecteurs().charger(premier.locataire(), premier.fournisseur())).contains(second);
    }

    @Test
    default void doitRefuserUnReglageSurUneVersionPerimee() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> connecteurs().enregistrer(connecteur,
                VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserUnReglageSurUneVersionQuiNExistePas() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> connecteurs().enregistrer(connecteur,
                new VersionAgregat(3)));
    }

    @Test
    default void doitRendreUneSanteNeuvePuisLaSanteNotee() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur connecteur = planifie(locataire, 24);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);
        SanteConnecteur neuve = connecteurs().sante(locataire, connecteur.fournisseur());
        SanteConnecteur notee = neuve.apresEchec(new SanteConnecteur.Echec(EchangesFabrique.LE, EchangeEchoue.RESEAU),
                PolitiqueResilience.PAR_DEFAUT).programmer(Optional.of(EchangesFabrique.LE.plusSeconds(60)));

        // Act
        connecteurs().noterSante(locataire, connecteur.fournisseur(), notee);

        // Assert
        assertThat(List.of(neuve, connecteurs().sante(locataire, connecteur.fournisseur()))).containsExactly(SanteConnecteur.NEUVE, notee);
    }

    @Test
    default void doitReserverUneFoisLesTiragesPlanifiesEchus() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur du = planifie(locataire, 24);
        Connecteur aLaDemande = planifie(locataire, 0);
        Connecteur futur = planifie(locataire, 24);
        List.of(du, aLaDemande, futur).forEach(connecteur -> connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE));
        connecteurs().noterSante(locataire, futur.fournisseur(), SanteConnecteur.NEUVE.programmer(Optional.of(
                EchangesFabrique.LE.plusSeconds(3600))));
        connecteurs().reserverTirages(locataire, EchangesFabrique.LE, Duration.ofMinutes(5), 10);

        // Act
        List<Connecteur> seconde = connecteurs().reserverTirages(locataire, EchangesFabrique.LE.plusSeconds(60), Duration.ofMinutes(5), 10);

        // Assert
        assertThat(List.of(seconde, connecteurs().sante(locataire, du.fournisseur()).prochainTirage()))
                .containsExactly(List.of(), Optional.of(EchangesFabrique.LE.plus(Duration.ofMinutes(5))));
    }

    @Test
    default void doitReserverLeTirageEchuDUnConnecteurActif() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur du = planifie(locataire, 24);
        connecteurs().enregistrer(du, VersionAgregat.INITIALE);

        // Act
        List<Connecteur> reserves = connecteurs().reserverTirages(locataire, EchangesFabrique.LE, Duration.ofMinutes(5), 10);

        // Assert
        assertThat(reserves).containsExactly(du);
    }

    @Test
    default void doitPartirDUneListeDHotesVidePuisLaRemplacer() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ListeHotesAutorises vide = hotes().charger(locataire);
        ListeHotesAutorises definie = vide.remplacer(new HotesAutorises(Set.of("b.example", "*.a.example")),
                EchangesFabrique.modification(0));

        // Act
        hotes().enregistrer(definie, VersionAgregat.INITIALE);

        // Assert
        assertThat(List.of(vide, hotes().charger(locataire))).containsExactly(ListeHotesAutorises.vide(locataire), definie);
    }

    @Test
    default void doitViderUneListeDHotesDefinieSurLaVersionLue() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        hotes().enregistrer(hotes().charger(locataire).remplacer(EchangesFabrique.hotes(), EchangesFabrique.modification(0)),
                VersionAgregat.INITIALE);
        ListeHotesAutorises videe = hotes().charger(locataire).remplacer(HotesAutorises.AUCUN, EchangesFabrique.modification(1));

        // Act
        hotes().enregistrer(videe, new VersionAgregat(1));

        // Assert
        assertThat(hotes().charger(locataire)).isEqualTo(videe);
    }

    @Test
    default void doitReserverDeNouveauUnTirageDontLEcheanceNoteeEstPassee() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur du = planifie(locataire, 24);
        connecteurs().enregistrer(du, VersionAgregat.INITIALE);
        connecteurs().noterSante(locataire, du.fournisseur(), SanteConnecteur.NEUVE.programmer(Optional.of(EchangesFabrique.LE)));

        // Act
        List<Connecteur> reserves = connecteurs().reserverTirages(locataire, EchangesFabrique.LE, Duration.ofMinutes(5), 10);

        // Assert
        assertThat(reserves).containsExactly(du);
        assertThat(connecteurs().sante(locataire, du.fournisseur()).prochainTirage())
                .contains(EchangesFabrique.LE.plus(Duration.ofMinutes(5)));
    }

    @Test
    default void doitRefuserDeRemplacerLesHotesSurUneVersionPerimee() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ListeHotesAutorises definie = hotes().charger(locataire).remplacer(EchangesFabrique.hotes(), EchangesFabrique.modification(0));
        hotes().enregistrer(definie, VersionAgregat.INITIALE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> hotes().enregistrer(definie, new VersionAgregat(4)));
    }

    @Test
    default void doitRefuserDeRemplacerDesHotesJamaisDefinisSurUneVersionPositive() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ListeHotesAutorises definie = hotes().charger(locataire).remplacer(EchangesFabrique.hotes(), EchangesFabrique.modification(0));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> hotes().enregistrer(definie, new VersionAgregat(1)));
    }

    @Test
    default void doitPresenterLeTableauDeBordAvecSanteEtQuarantaineDuDernierTirage() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        Connecteur connecteur = EchangesFabrique.connecteur(locataire, EchangesFabrique.fournisseur(), "rest-json",
                Set.of(Capacite.PRIX, Capacite.BONS));
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);
        connecteurs().noterSante(locataire, connecteur.fournisseur(), SanteConnecteur.NEUVE.apresSucces(EchangesFabrique.LE));
        consigner(locataire, connecteur.fournisseur(), EchangesFabrique.LE.minusSeconds(60), 7);
        consigner(locataire, connecteur.fournisseur(), EchangesFabrique.LE, 2);

        // Act
        Page<ConnecteurVue> page = lecture().connecteurs(locataire, new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> assertThat(List.of(vue.reglage().capacites(),
                vue.sante().dernierSucces(), vue.sante().quarantaine(), vue.version(), vue.reglage().secret()))
                .containsExactly(List.of("BONS", "PRIX"), Optional.of(EchangesFabrique.LE), 2, 1L, Optional.of("fournisseur-essai")));
    }

    @Test
    default void doitLireLeConnecteurDUnFournisseurSansJournal() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.BONS);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act
        Optional<ConnecteurVue> vue = lecture().connecteur(connecteur.locataire(), connecteur.fournisseur());

        // Assert
        assertThat(vue).get().satisfies(lue -> assertThat(List.of(lue.fournisseur(), lue.sante().quarantaine(),
                lue.sante().echecsConsecutifs(), lue.reglage().adresse())).containsExactly(connecteur.fournisseur().valeur(), 0, 0,
                Optional.of(EchangesFabrique.ADRESSE)));
    }

    @Test
    default void doitRendreUnTableauDeBordVidePourUnTenantSansConnecteur() {
        // Act
        Page<ConnecteurVue> page = lecture().connecteurs(EchangesFabrique.locataire(), new Pagination(1, 20));

        // Assert
        assertThat(List.of(page.elements(), page.total())).containsExactly(List.of(), 0L);
    }

    @Test
    default void doitTaireAuTableauDeBordLeConnecteurDUnAutreTenant() {
        // Arrange
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);
        connecteurs().enregistrer(connecteur, VersionAgregat.INITIALE);

        // Act
        Optional<ConnecteurVue> vue = lecture().connecteur(EchangesFabrique.locataire(), connecteur.fournisseur());

        // Assert
        assertThat(vue).isEmpty();
    }

    private void consigner(LocataireId locataire, FournisseurId fournisseur, Instant le, int quarantaine) {
        journal().consigner(locataire, new Echange(locataire, fournisseur, new Echange.Nature(TypeEchange.PRIX, ResultatEchange.SUCCES,
                le, Duration.ofMillis(5)), new Echange.Resume(10, quarantaine, Optional.empty(), Optional.empty())));
    }
}
