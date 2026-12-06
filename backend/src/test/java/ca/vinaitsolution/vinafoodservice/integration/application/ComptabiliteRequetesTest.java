package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurComptableRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerChargementsComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerCorrespondancesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerObjetsInternesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerProtocolesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerRejetsChargementRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireConnecteurComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerChargementsComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerCorrespondancesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerEnvoisComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerObjetsInternesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerProtocolesComptablesGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerRejetsChargementGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ComptabiliteFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lectures du connecteur financier (VF-27) : réglage et fraîcheur, référentiels, journal, quarantaine ; portée sur tout le tenant. */
class ComptabiliteRequetesTest {

    private final ComptabiliteEssai essai = new ComptabiliteEssai();

    @Test
    void doitLireLeConnecteurEtSaFraicheur() {
        // Arrange
        essai.regler(ComptabiliteFabrique.TOUTES, true);

        // Act
        Optional<ConnecteurComptableVue> vue = new LireConnecteurComptableGestionnaire(essai.memoire, essai.portee())
                .traiter(new LireConnecteurComptableRequete(essai.locataire));

        // Assert
        assertThat(vue).hasValueSatisfying(trouve -> assertThat(trouve.fraicheur().connecteurActif()).isTrue());
    }

    @Test
    void doitReserverLaLectureAUnePorteeSurToutLeTenant() {
        // Arrange
        essai.restreindre(PermissionIntegration.LIRE.code(), essai.site);
        LireConnecteurComptableGestionnaire gestionnaire = new LireConnecteurComptableGestionnaire(essai.memoire, essai.portee());
        LireConnecteurComptableRequete requete = new LireConnecteurComptableRequete(essai.locataire);

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitListerLesCorrespondancesDUneNature() {
        // Arrange
        essai.correspondre(TypeCorrespondance.CENTRE_COUTS, "CC100", essai.site);
        essai.correspondre(TypeCorrespondance.FOURNISSEUR, "F100", essai.fournisseur);

        // Act
        Page<CorrespondanceVue> page = new ListerCorrespondancesComptablesGestionnaire(essai.memoire, essai.portee())
                .traiter(new ListerCorrespondancesComptablesRequete(essai.locataire, Optional.of(TypeCorrespondance.FOURNISSEUR),
                        ComptabiliteEssai.PREMIERE));

        // Assert
        assertThat(page.elements()).containsExactly(new CorrespondanceVue("FOURNISSEUR", "F100", essai.fournisseur));
    }

    @Test
    void doitListerLesEnvois() {
        // Arrange
        essai.memoire.programmer(ComptabiliteFabrique.envoi(essai.locataire, TypeEnvoiComptable.ENGAGEMENT, UUID.randomUUID()));

        // Act
        Page<EnvoiComptableVue> page = new ListerEnvoisComptablesGestionnaire(essai.memoire, essai.portee())
                .traiter(new ListerEnvoisComptablesRequete(essai.locataire, Optional.empty(), ComptabiliteEssai.PREMIERE));

        // Assert
        assertThat(page.total()).isEqualTo(1);
    }

    @Test
    void doitListerLesChargementsEtLeursRejets() {
        // Arrange
        ChargementComptable chargement = ComptabiliteFabrique.chargement(essai.locataire, TypeChargement.BUDGETS, EchangesFabrique.LE,
                Optional.empty());
        essai.memoire.consigner(chargement);

        // Act
        Page<ChargementComptableVue> page = new ListerChargementsComptablesGestionnaire(essai.memoire, essai.portee())
                .traiter(new ListerChargementsComptablesRequete(essai.locataire, ComptabiliteEssai.PREMIERE));

        // Assert
        Optional<Page<LigneRejeteeVue>> rejets = new ListerRejetsChargementGestionnaire(essai.memoire, essai.portee())
                .traiter(new ListerRejetsChargementRequete(essai.locataire, chargement.id(), ComptabiliteEssai.PREMIERE));
        assertThat(page.elements()).extracting(ChargementComptableVue::id).containsExactly(chargement.id().valeur());
        assertThat(rejets).hasValueSatisfying(trouves -> assertThat(trouves.elements()).isEmpty());
    }

    @Test
    void doitListerLesProtocolesOfferts() {
        // Act
        List<String> codes = new ListerProtocolesComptablesGestionnaire(essai.passerelles, essai.portee())
                .traiter(new ListerProtocolesComptablesRequete(essai.locataire));

        // Assert
        assertThat(codes).containsExactly("demonstration", ComptabiliteEssai.PROTOCOLE);
    }

    @Test
    void doitProposerLesSitesEtLesFournisseursMaisAucunArticle() {
        // Arrange
        ListerObjetsInternesGestionnaire gestionnaire = new ListerObjetsInternesGestionnaire(essai.sites(), essai.fournisseurs(),
                essai.portee());

        // Act
        List<List<ObjetInterneVue>> objets = List.of(gestionnaire.traiter(new ListerObjetsInternesRequete(essai.locataire,
                TypeCorrespondance.CENTRE_COUTS)), gestionnaire.traiter(new ListerObjetsInternesRequete(essai.locataire,
                TypeCorrespondance.FOURNISSEUR)), gestionnaire.traiter(new ListerObjetsInternesRequete(essai.locataire,
                TypeCorrespondance.ARTICLE)));

        // Assert
        assertThat(objets).containsExactly(List.of(new ObjetInterneVue(essai.site, "S-01", "Site fictif")),
                List.of(new ObjetInterneVue(essai.fournisseur, "FRN-01", "Fournisseur fictif")), List.of());
    }
}
