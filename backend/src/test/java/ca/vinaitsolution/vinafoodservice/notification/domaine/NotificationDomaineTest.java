package ca.vinaitsolution.vinafoodservice.notification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.PermissionNotification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.StatutNotification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Règles du domaine des notifications (MT-08 a) : adresses, destinataires par type, tentatives et échecs (CA-4). */
class NotificationDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    @Test
    void doitAccepterUneAdresseCourrielSimple() {
        // Act
        AdresseCourriel adresse = new AdresseCourriel("vinafood.equipe@camp-boreal.exemple.ca");

        // Assert
        assertThat(adresse.valeur()).isEqualTo("vinafood.equipe@camp-boreal.exemple.ca");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "sans-arobase", "a@b", "a b@exemple.ca", "a@exemple.ca\nBcc: x@y.ca", "<a@exemple.ca>", "a@exemple.c"})
    void doitRefuserUneAdresseMalFormeeOuPorteuseDEnTete(String texte) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new AdresseCourriel(texte));
    }

    @Test
    void doitRefuserUneAdresseTropLongue() {
        // Arrange
        String longue = "a@" + "b".repeat(250) + ".ca";

        // Act
        boolean valide = AdresseCourriel.estValide(longue);

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitRefuserUneAdresseAbsente() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AdresseCourriel(null));
    }

    @Test
    void doitTrouverUnTypeParSonNomEtSaVue() {
        // Act
        Optional<TypeNotification> type = TypeNotification.designable("MESSAGE_EN_EXCEPTION");

        // Assert
        assertThat(type).contains(TypeNotification.MESSAGE_EN_EXCEPTION);
        assertThat(type.orElseThrow().chemin()).isEqualTo("/administration/integration");
        assertThat(TypeNotification.ALERTE_PORTEUR.chemin()).isEqualTo("/alertes");
        assertThat(TypeNotification.designable("INCONNU")).isEmpty();
        assertThat(TypeNotification.designable("BON_DE_COMMANDE")).isEmpty();
        assertThat(TypeNotification.BON_DE_COMMANDE.estDesignable()).isFalse();
    }

    @Test
    void doitExposerLaPermissionEtLIdentifiant() {
        // Act
        String code = PermissionNotification.ADMINISTRER.code();

        // Assert
        assertThat(code).isEqualTo("notification.administrer");
        assertThatNullPointerException().isThrownBy(() -> new NotificationId(null));
    }

    @Test
    void doitRendreLesAdressesDUnTypeOuAucune() {
        // Arrange
        Destinataires destinataires = new Destinataires(LOCATAIRE, Map.of(TypeNotification.ALERTE_PORTEUR,
                Set.of(new AdresseCourriel("a@exemple.ca"))));

        // Act
        Set<AdresseCourriel> pourAlerte = destinataires.pour(TypeNotification.ALERTE_PORTEUR);

        // Assert
        assertThat(pourAlerte).extracting(AdresseCourriel::valeur).containsExactly("a@exemple.ca");
        assertThat(destinataires.pour(TypeNotification.MESSAGE_EN_EXCEPTION)).isEmpty();
        assertThat(Destinataires.aucun(LOCATAIRE).parType()).isEmpty();
    }

    @Test
    void doitRefuserPlusDeVingtDestinatairesPourUnType() {
        // Arrange
        Set<AdresseCourriel> adresses = IntStream.rangeClosed(1, 21).mapToObj(i -> new AdresseCourriel("a" + i + "@exemple.ca"))
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Destinataires(LOCATAIRE, Map.of(TypeNotification.ALERTE_PORTEUR, adresses)));
    }

    @Test
    void doitRefuserUneReferenceDAvisDeRangNegatif() {
        // Arrange
        UUID objet = UUID.randomUUID();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ReferenceAvis(objet, -1)).withMessage("Rang négatif");
    }

    @Test
    void doitRefuserUneReferenceDAvisSansObjet() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ReferenceAvis(null, 0)).withMessage("objet");
    }

    @Test
    void doitRefuserDesDestinatairesSansTenant() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> Destinataires.aucun(null));
    }

    @Test
    void doitPreparerUneNotificationEnAttenteSansTentative() {
        // Act
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT);

        // Assert
        assertThat(notification.suivi()).isEqualTo(Notification.Suivi.INITIAL);
        assertThat(notification.identite().type()).isEqualTo(TypeNotification.ALERTE_PORTEUR);
        assertThat(notification.id()).isEqualTo(notification.identite().id());
    }

    @Test
    void doitMarquerUneNotificationEnvoyee() {
        // Arrange
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT);

        // Act
        notification.envoyee(MAINTENANT.plusSeconds(5));

        // Assert
        assertThat(notification.suivi()).isEqualTo(new Notification.Suivi(StatutNotification.ENVOYEE, 1, Optional.empty(),
                Optional.of(MAINTENANT.plusSeconds(5))));
    }

    @Test
    void doitGarderEnAttenteApresUnEchecPassagerAvantLaTroisiemeTentative() {
        // Arrange
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT);
        notification.echouee("echec-passager", MAINTENANT);

        // Act
        notification.echouee("echec-passager", MAINTENANT.plusSeconds(60));

        // Assert
        assertThat(notification.suivi()).isEqualTo(new Notification.Suivi(StatutNotification.EN_ATTENTE, 2, Optional.of("echec-passager"),
                Optional.of(MAINTENANT.plusSeconds(60))));
    }

    @Test
    void doitMarquerEnEchecALaTroisiemeTentativeManquee() {
        // Arrange
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT);
        notification.echouee("echec-passager", MAINTENANT);
        notification.echouee("echec-passager", MAINTENANT);

        // Act
        notification.echouee("echec-passager", MAINTENANT);

        // Assert
        assertThat(notification.suivi().statut()).isEqualTo(StatutNotification.ECHEC);
        assertThat(notification.suivi().tentatives()).isEqualTo(Notification.TENTATIVES_MAXIMALES);
    }

    @Test
    void doitAbandonnerSansNouvelleTentativeQuandLeCanalNEstPasConfigure() {
        // Arrange
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT);

        // Act
        notification.abandonnee("canal-non-configure", MAINTENANT);

        // Assert
        assertThat(notification.suivi()).isEqualTo(new Notification.Suivi(StatutNotification.ECHEC, 1, Optional.of("canal-non-configure"),
                Optional.of(MAINTENANT)));
    }

    @Test
    void doitRefuserUneIdentiteIncomplete() {
        // Arrange
        NotificationId id = new NotificationId(UUID.randomUUID());
        AdresseCourriel adresse = new AdresseCourriel("a@exemple.ca");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Notification.Identite(id, LOCATAIRE, TypeNotification.ALERTE_PORTEUR, adresse, null));
    }

    @Test
    void doitRefuserUnSuiviIncomplet() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Notification.Suivi(StatutNotification.EN_ATTENTE, 0, Optional.empty(), null));
    }

    @Test
    void doitPreparerUneNotificationDansLaLangueChoisieOuBilingue() {
        // Arrange
        Notification.Identite identite = NotificationFabrique.preparee(LOCATAIRE, "a@exemple.ca", MAINTENANT).identite();

        // Act
        Notification unilingue = Notification.preparer(identite, LangueCourriel.FR_CA);

        // Assert
        assertThat(unilingue.langue()).contains(LangueCourriel.FR_CA);
        assertThat(unilingue.suivi()).isEqualTo(Notification.Suivi.INITIAL);
        assertThat(Notification.preparer(identite).langue()).isEmpty();
        assertThatNullPointerException().isThrownBy(() -> new Notification(identite, Notification.Suivi.INITIAL, null));
    }

    @Test
    void doitReconnaitreLesLanguesDeLaPlateformeSeulement() {
        // Act
        List<Optional<LangueCourriel>> langues = Stream.of("en-CA", "fr-CA", "es-MX").map(LangueCourriel::parEtiquette).toList();

        // Assert
        assertThat(langues).containsExactly(Optional.of(LangueCourriel.EN_CA), Optional.of(LangueCourriel.FR_CA), Optional.empty());
        assertThat(LangueCourriel.EN_CA.etiquette()).isEqualTo("en-CA");
    }

    @Test
    void doitAdresserLesAvisDAlertesSansDesignationVersMesAvis() {
        // Act
        TypeNotification type = TypeNotification.AVIS_ALERTES;

        // Assert
        assertThat(type.estDesignable()).isFalse();
        assertThat(type.chemin()).isEqualTo("/alertes#mes-avis");
        assertThat(TypeNotification.designable("AVIS_ALERTES")).isEmpty();
    }

    @Test
    void doitGarderLaReferenceDeLObjetAnnonce() {
        // Arrange
        ReferenceAvis commande = new ReferenceAvis(UUID.randomUUID(), 2);
        Notification preparee = NotificationFabrique.preparee(LOCATAIRE, "fournisseur@exemple.ca", MAINTENANT);

        // Act
        Notification referencee = preparee.referencee(Optional.of(commande));

        // Assert
        assertThat(referencee.reference()).contains(commande);
        assertThat(referencee.identite()).isEqualTo(preparee.identite());
        assertThat(preparee.reference()).isEmpty();
    }

    @Test
    void doitSeDireEnEchecApresLAbandon() {
        // Arrange
        Notification notification = NotificationFabrique.preparee(LOCATAIRE, "fournisseur@exemple.ca", MAINTENANT);
        boolean avant = notification.estEnEchec();

        // Act
        notification.abandonnee("notification.canal-non-configure", MAINTENANT);

        // Assert
        assertThat(List.of(avant, notification.estEnEchec())).containsExactly(false, true);
    }
}
