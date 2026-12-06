package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireHotesAutorisesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEchangesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisBonsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerFournisseursConnectablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireHotesAutorisesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEchangesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisBonsGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerFournisseursConnectablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurNommeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.HotesAutorisesVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lectures des échanges fournisseurs (VF-28) : tableau de bord nommé, fiche, hôtes, stratégies, fournisseurs, journal, envois. */
class EchangesRequetesTest {

    private final EchangesEssai essai = new EchangesEssai();
    private final LocataireId locataire = EchangesFabrique.locataire();

    private Connecteur connecte() {
        Connecteur connecteur = EchangesFabrique.connecteur(locataire, essai.fournisseurConnu(), "rest-json", Set.of(Capacite.PRIX));
        essai.memoire.enregistrer(connecteur, VersionAgregat.INITIALE);
        return connecteur;
    }

    @Test
    void doitNommerChaqueConnecteurDuTableauDeBordParSonFournisseur() {
        // Arrange
        connecte();
        essai.memoire.enregistrer(EchangesFabrique.connecteur(locataire, EchangesFabrique.fournisseur(), "rest-json",
                Set.of(Capacite.BONS)), VersionAgregat.INITIALE);
        ListerConnecteursGestionnaire gestionnaire = new ListerConnecteursGestionnaire(essai.memoire, essai.fournisseurs(),
                essai.portee());

        // Act
        Page<ConnecteurNommeVue> page = gestionnaire.traiter(new ListerConnecteursRequete(locataire, EchangesEssai.PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(ConnecteurNommeVue::fournisseurCode).containsExactlyInAnyOrder("FRN-ESSAI", "");
    }

    @Test
    void doitReserverLeTableauDeBordAUnePorteeSurToutLeTenant() {
        // Arrange
        essai.restreindre("integration.lire", UUID.randomUUID());
        ListerConnecteursGestionnaire gestionnaire = new ListerConnecteursGestionnaire(essai.memoire, essai.fournisseurs(),
                essai.portee());
        ListerConnecteursRequete requete = new ListerConnecteursRequete(locataire, EchangesEssai.PREMIERE);

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitLireLaFicheDUnConnecteur() {
        // Arrange
        Connecteur connecteur = connecte();

        // Act
        Optional<ConnecteurVue> vue = new LireConnecteurGestionnaire(essai.memoire, essai.portee())
                .traiter(new LireConnecteurRequete(locataire, connecteur.fournisseur()));

        // Assert
        assertThat(vue).get().extracting(ConnecteurVue::version).isEqualTo(1L);
    }

    @Test
    void doitLireLesHotesAutorisesTriesEtLeurVersion() {
        // Arrange
        essai.autoriserHote(locataire);

        // Act
        Optional<HotesAutorisesVue> vue = new LireHotesAutorisesGestionnaire(essai.memoire, essai.portee())
                .traiter(new LireHotesAutorisesRequete(locataire));

        // Assert
        assertThat(vue).contains(new HotesAutorisesVue(List.of(EchangesFabrique.HOTE), 1));
    }

    @Test
    void doitListerLesStrategiesOffertesTriees() {
        // Act
        List<String> codes = new ListerProtocolesGestionnaire(essai.disponibles, essai.portee())
                .traiter(new ListerProtocolesRequete(locataire));

        // Assert
        assertThat(codes).containsExactly("demonstration", "rest-json");
    }

    @Test
    void doitListerLesFournisseursConnectables() {
        // Act
        List<FournisseurConnectableVue> fournisseurs = new ListerFournisseursConnectablesGestionnaire(essai.fournisseurs(), essai.portee())
                .traiter(new ListerFournisseursConnectablesRequete(locataire));

        // Assert
        assertThat(fournisseurs).extracting(FournisseurConnectableVue::code).containsExactly("FRN-ESSAI");
    }

    @Test
    void doitListerLeJournalDUnFournisseur() {
        // Arrange
        essai.memoire.consigner(locataire, new Echange(locataire, essai.fournisseurConnu(), new Echange.Nature(TypeEchange.TEST,
                ResultatEchange.SUCCES, EchangesFabrique.LE, Duration.ZERO), new Echange.Resume(0, 0, Optional.empty(), Optional.empty())));

        // Act
        Page<EchangeVue> page = new ListerEchangesGestionnaire(essai.memoire, essai.portee()).traiter(new ListerEchangesRequete(locataire,
                Optional.of(essai.fournisseurConnu()), EchangesEssai.PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(EchangeVue::type).containsExactly("TEST");
    }

    @Test
    void doitListerLesEnvoisParEtat() {
        // Arrange
        essai.memoire.programmer(EchangesFabrique.envoi(locataire, essai.fournisseurConnu(), UUID.randomUUID()));

        // Act
        Page<EnvoiBonVue> page = new ListerEnvoisBonsGestionnaire(essai.memoire, essai.portee()).traiter(new ListerEnvoisBonsRequete(
                locataire, Optional.of(EtatEnvoi.EN_ATTENTE), EchangesEssai.PREMIERE));

        // Assert
        assertThat(page.total()).isEqualTo(1L);
    }
}
