package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RemplacerProfilODataCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RemplacerProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireProfilODataRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireProfilODataGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ProfilODataVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ProfilsODataMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * VF-47 (ADR 0175) : lecture et remplacement du profil OData du connecteur comptable — défaut tant qu'aucun n'est enregistré, saisie
 * jugée nom par nom (toutes les erreurs ensemble), version lue, fonction administrative sur tout le tenant.
 */
class ProfilODataGestionnairesTest {

    private final ProfilsODataMemoire profils = new ProfilsODataMemoire();
    private final LocataireId locataire = EchangesFabrique.locataire();
    private final HorlogeReglable horloge = new HorlogeReglable(EchangesFabrique.LE);
    private PorteeUtilisateur portee = permission -> Optional.empty();

    private LireProfilODataGestionnaire lire() {
        return new LireProfilODataGestionnaire(profils, new PorteeEchanges(portee));
    }

    private RemplacerProfilODataGestionnaire remplacer() {
        return new RemplacerProfilODataGestionnaire(profils, new PorteeEchanges(portee), horloge);
    }

    private static Map<String, String> codes(Map<? extends Enum<?>, NomOData> noms) {
        Map<String, String> codes = new HashMap<>();
        noms.forEach((cle, nom) -> codes.put(cle.name(), nom.valeur()));
        return codes;
    }

    private static RemplacerProfilODataCommande.Saisie saisieParDefaut() {
        ProfilOData.Contenu defaut = ProfilOData.Contenu.PAR_DEFAUT;
        return new RemplacerProfilODataCommande.Saisie(codes(defaut.collections()), codes(defaut.champs()),
                Optional.of("LastChangeDateTime"), Optional.of("BASIC"));
    }

    private RemplacerProfilODataCommande commande(RemplacerProfilODataCommande.Saisie saisie, long versionLue) {
        return new RemplacerProfilODataCommande(locataire, saisie, new VersionAgregat(versionLue), EchangesFabrique.AUTEUR);
    }

    @Test
    void doitRendreLeProfilParDefautEnVersionZero() {
        // Act
        ProfilODataVue vue = lire().traiter(new LireProfilODataRequete(locataire));

        // Assert
        assertThat(vue.version()).isZero();
        assertThat(vue.collections()).containsEntry("BUDGETS", "Budgets").containsEntry("LIGNES_FACTURE", "Items").hasSize(6);
        assertThat(vue.champs()).containsEntry("CENTRE_COUTS", "CostCenter").containsEntry("DATE_IMPUTATION", "PostingDate");
        assertThat(vue.filtreIncremental()).isEqualTo("LastChangeDateTime");
        assertThat(vue.envoiSecret()).isEqualTo("BASIC");
    }

    @Test
    void doitLireUneSaisieSansCollectionsNiChampsCommeDesCorrespondancesVides() {
        // Act
        RemplacerProfilODataCommande.Saisie saisie = new RemplacerProfilODataCommande.Saisie(null, null, Optional.empty(),
                Optional.empty());

        // Assert
        assertThat(saisie.collections()).isEmpty();
        assertThat(saisie.champs()).isEmpty();
    }

    @Test
    void doitRemplacerLeProfilEtLeRelire() {
        // Arrange
        Map<String, String> collections = new HashMap<>(saisieParDefaut().collections());
        collections.put("BUDGETS", " ZBudgetsCds ");
        RemplacerProfilODataCommande.Saisie saisie = new RemplacerProfilODataCommande.Saisie(collections, saisieParDefaut().champs(),
                Optional.of("ChangedOn"), Optional.of("CORPS"));

        // Act
        VersionEnregistreeVue version = remplacer().traiter(commande(saisie, 0));

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(lire().traiter(new LireProfilODataRequete(locataire))).satisfies(vue -> {
            assertThat(vue.collections()).containsEntry("BUDGETS", "ZBudgetsCds");
            assertThat(vue.filtreIncremental()).isEqualTo("ChangedOn");
            assertThat(vue.envoiSecret()).isEqualTo(EnvoiSecret.CORPS.name());
            assertThat(vue.version()).isEqualTo(1);
        });
        assertThat(profils.charger(locataire)).get().satisfies(profil -> assertThat(profil.revision().le()).isEqualTo(EchangesFabrique.LE));
    }

    @Test
    void doitRendreToutesLesErreursDeSaisieEnsemble() {
        // Arrange
        Map<String, String> collections = new HashMap<>(saisieParDefaut().collections());
        collections.put("BUDGETS", "Budgets?$top=1");
        collections.put("INCONNUE", "X");
        Map<String, String> champs = new HashMap<>(saisieParDefaut().champs());
        champs.remove("DEVISE");
        RemplacerProfilODataCommande commande = commande(new RemplacerProfilODataCommande.Saisie(collections, champs, Optional.empty(),
                Optional.of("basic")), 0);
        RemplacerProfilODataGestionnaire gestionnaire = remplacer();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().containsExactlyInAnyOrder(
                        new ErreurChamp("collections.INCONNUE", "integration.profil.code-inconnu"),
                        new ErreurChamp("collections.BUDGETS", NomOData.INVALIDE),
                        new ErreurChamp("champs.DEVISE", NomOData.INVALIDE),
                        new ErreurChamp("filtreIncremental", NomOData.INVALIDE),
                        new ErreurChamp("envoiSecret", "integration.profil.envoi-invalide"));
    }

    @Test
    void doitRefuserUnNomEnDoubleDansUneCollection() {
        // Arrange
        Map<String, String> champs = new HashMap<>(saisieParDefaut().champs());
        champs.put("NATURE", "Reference");
        RemplacerProfilODataCommande commande = commande(new RemplacerProfilODataCommande.Saisie(saisieParDefaut().collections(), champs,
                Optional.of("LastChangeDateTime"), Optional.of("BASIC")), 0);
        RemplacerProfilODataGestionnaire gestionnaire = remplacer();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("champs.NATURE", ProfilOData.CHAMP_EN_DOUBLE));
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        remplacer().traiter(commande(saisieParDefaut(), 0));
        RemplacerProfilODataCommande commande = commande(saisieParDefaut(), 0);
        RemplacerProfilODataGestionnaire gestionnaire = remplacer();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitReserverLaLectureALaConnexionSurToutLeTenant() {
        // Arrange
        portee = permission -> Optional.of(Set.of(UUID.randomUUID()));
        LireProfilODataGestionnaire gestionnaire = lire();
        LireProfilODataRequete requete = new LireProfilODataRequete(locataire);

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(requete));
    }

    @Test
    void doitReserverLeRemplacementALaConnexionSurToutLeTenant() {
        // Arrange
        portee = permission -> Optional.of(Set.of(UUID.randomUUID()));
        RemplacerProfilODataCommande commande = commande(saisieParDefaut(), 0);
        RemplacerProfilODataGestionnaire gestionnaire = remplacer();

        // Act & Assert
        assertThatExceptionOfType(EchangesHorsPortee.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }
}
