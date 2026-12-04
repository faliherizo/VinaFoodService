package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RemplacerParametresTarificationCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.RemplacerParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireParametresTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ParametresTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ParametresTarificationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Seuil de variation du tenant sur doublures (VF-03, CA-8) : 25 % par défaut, remplacé sur la version lue, portée. */
class ParametresTarificationGestionnairesTest {

    private static final VersionAgregat V0 = VersionAgregat.INITIALE;

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final ParametresTarificationRepositoryMemoire parametres = new ParametresTarificationRepositoryMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(TarificationFabrique.INSTANT);
    private final RemplacerParametresTarificationGestionnaire remplacement = new RemplacerParametresTarificationGestionnaire(parametres,
            PorteeTarificationFixe.ouverteA(PermissionTarification.ECRIRE), horloge);
    private final LireParametresTarificationGestionnaire lecture = new LireParametresTarificationGestionnaire(parametres,
            PorteeTarificationFixe.ouverteA(PermissionTarification.LIRE));

    @Test
    void doitEnregistrerUnPremierSeuilALaVersionUn() {
        // Act
        VersionEnregistreeVue vue = remplacement.traiter(remplacer(Optional.of(40), V0));

        // Assert
        assertThat(vue).isEqualTo(new VersionEnregistreeVue(1));
        assertThat(parametres.charger(locataire)).contains(new ParametresTarification(locataire, new SeuilVariation(40),
                new Revision(new VersionAgregat(1), Optional.of(TarificationFabrique.AUTEUR), TarificationFabrique.INSTANT)));
    }

    @Test
    void doitRemplacerLeSeuilEnregistreSurLaVersionLue() {
        // Arrange
        remplacement.traiter(remplacer(Optional.of(40), V0));

        // Act
        VersionEnregistreeVue vue = remplacement.traiter(remplacer(Optional.of(15), new VersionAgregat(1)));

        // Assert
        assertThat(vue).isEqualTo(new VersionEnregistreeVue(2));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1001})
    void doitRefuserUnSeuilHorsBornes(int seuil) {
        // Arrange
        RemplacerParametresTarificationCommande commande = remplacer(Optional.of(seuil), V0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("seuilVariation", "tarification.parametres.seuil-invalide"));
    }

    @Test
    void doitRefuserUnSeuilAbsent() {
        // Arrange
        RemplacerParametresTarificationCommande commande = remplacer(Optional.empty(), V0);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> remplacement.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("seuilVariation", "tarification.parametres.seuil-invalide"));
    }

    @Test
    void doitRefuserUnRemplacementPrepareSurUneVersionDepassee() {
        // Arrange
        remplacement.traiter(remplacer(Optional.of(40), V0));
        RemplacerParametresTarificationCommande depassee = remplacer(Optional.of(15), V0);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> remplacement.traiter(depassee));
    }

    @Test
    void doitExigerLaPermissionDEcrirePourRemplacer() {
        // Arrange
        RemplacerParametresTarificationGestionnaire horsPortee = new RemplacerParametresTarificationGestionnaire(parametres,
                ecritureFermee(), horloge);
        RemplacerParametresTarificationCommande commande = remplacer(Optional.of(40), V0);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitLireLeSeuilParDefautALaVersionZero() {
        // Act
        ParametresTarificationVue vue = lecture.traiter(new LireParametresTarificationRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresTarificationVue(25, 0));
    }

    @Test
    void doitLireLeSeuilEnregistreEtSaVersion() {
        // Arrange
        remplacement.traiter(remplacer(Optional.of(40), V0));

        // Act
        ParametresTarificationVue vue = lecture.traiter(new LireParametresTarificationRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresTarificationVue(40, 1));
    }

    @Test
    void doitExigerLaPermissionDeLirePourLire() {
        // Arrange
        LireParametresTarificationGestionnaire horsPortee = new LireParametresTarificationGestionnaire(parametres,
                PorteeTarificationFixe.fermeeA(PermissionTarification.LIRE));
        LireParametresTarificationRequete requete = new LireParametresTarificationRequete(locataire);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> horsPortee.traiter(requete));
    }

    private static PorteeTarification ecritureFermee() {
        return PorteeTarificationFixe.fermeeA(PermissionTarification.ECRIRE);
    }

    private RemplacerParametresTarificationCommande remplacer(Optional<Integer> seuil, VersionAgregat versionLue) {
        return new RemplacerParametresTarificationCommande(locataire, seuil, versionLue, TarificationFabrique.AUTEUR);
    }
}
