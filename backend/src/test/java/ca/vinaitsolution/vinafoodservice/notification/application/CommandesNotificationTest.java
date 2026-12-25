package ca.vinaitsolution.vinafoodservice.notification.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.AdresserNotificationCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.DefinirDestinatairesCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.ExpedierNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.PreparerNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.AdresserNotificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.DefinirDestinatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.ExpedierNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire.PreparerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.AvisEnEchecVue;
import ca.vinaitsolution.vinafoodservice.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.LireDestinatairesRequete;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.ListerNotificationsRequete;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire.LireDestinatairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire.ListerNotificationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.CourrielVue;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.DestinatairesVue;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.ReferenceAvis;
import ca.vinaitsolution.vinafoodservice.notification.doublure.DestinatairesMemoire;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationFabrique;
import ca.vinaitsolution.vinafoodservice.notification.doublure.NotificationMemoire;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Destinataires, préparation (CA-1, CA-3), expédition et reprises (CA-4) des notifications, sur doublures. */
class CommandesNotificationTest {

    private static final Acteur ACTEUR = new Acteur("admin-1");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DestinatairesMemoire destinataires = new DestinatairesMemoire();
    private final NotificationMemoire notifications = new NotificationMemoire();
    private final List<CourrielVue> envoyes = new ArrayList<>();
    private final RedactionNotification redaction = (type, chemin, destinataire) -> new CourrielVue(destinataire, "Sujet " + type,
            "https://vinafood.exemple.test" + chemin);

    @Test
    void doitPreparerUneNotificationParAdresseDesigneePourLeType() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of(" vinafood@exemple.ca ", "garde@exemple.ca"), "MESSAGE_EN_EXCEPTION", List.of("echanges@exemple.ca")));

        // Act
        int preparees = preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));

        // Assert
        assertThat(preparees).isEqualTo(2);
        assertThat(lister()).extracting(NotificationVue::destinataire).containsExactlyInAnyOrder("vinafood@exemple.ca", "garde@exemple.ca");
        assertThat(lister()).allSatisfy(vue -> assertThat(vue.statut()).isEqualTo("EN_ATTENTE"));
    }

    @Test
    void doitNePreparerAucuneNotificationSansDestinataire() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of()));

        // Act
        int preparees = preparation().traiter(new PreparerNotificationsCommande(locataire, "MESSAGE_EN_EXCEPTION"));

        // Assert
        assertThat(preparees).isZero();
        assertThat(new LireDestinatairesGestionnaire(destinataires).traiter(new LireDestinatairesRequete(locataire)))
                .contains(new DestinatairesVue(Map.of(), List.of("ALERTE_PORTEUR", "MESSAGE_EN_EXCEPTION", "EVENEMENT_SECURITE",
                        "REPONSE_FOURNISSEUR")));
    }

    @Test
    void doitRendreLesAdressesTrieesParType() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("z@exemple.ca", "a@exemple.ca")));

        // Act
        Optional<DestinatairesVue> vue = new LireDestinatairesGestionnaire(destinataires).traiter(new LireDestinatairesRequete(locataire));

        // Assert
        assertThat(vue).get().extracting(DestinatairesVue::parType).isEqualTo(Map.of("ALERTE_PORTEUR", List.of("a@exemple.ca", "z@exemple.ca")));
    }

    @Test
    void doitRefuserParChampUnTypeInconnuEtUneAdresseInvalide() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of("INCONNU", List.of("a@exemple.ca"),
                        "ALERTE_PORTEUR", List.of("pas-une-adresse"))))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("destinataires.ALERTE_PORTEUR",
                        "notification.adresse-invalide"), new ErreurChamp("destinataires.INCONNU", "notification.type-inconnu")));
    }

    @Test
    void doitRefuserDeDesignerLesDestinatairesDUnTypeAdresseParSonEvenement() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of("BON_DE_COMMANDE", List.of("a@exemple.ca"))))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("destinataires.BON_DE_COMMANDE",
                        "notification.type-inconnu")));
    }

    @Test
    void doitPreparerLaNotificationPourLAdresseDeLEvenement() {
        // Arrange
        AdresserNotificationGestionnaire adressage = new AdresserNotificationGestionnaire(notifications, UUID::randomUUID,
                NotificationFabrique.horloge());

        // Act
        adressage.traiter(new AdresserNotificationCommande(locataire, "BON_DE_COMMANDE", "commandes@fournisseur-fictif.example"));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.type()).isEqualTo("BON_DE_COMMANDE");
            assertThat(vue.destinataire()).isEqualTo("commandes@fournisseur-fictif.example");
            assertThat(vue.statut()).isEqualTo("EN_ATTENTE");
        });
    }

    @Test
    void doitRefuserPlusDeVingtAdressesDistinctes() {
        // Arrange
        List<String> adresses = IntStream.rangeClosed(1, 21).mapToObj(i -> "a" + i + "@exemple.ca").toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(Map.of("MESSAGE_EN_EXCEPTION", adresses)))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp("destinataires.MESSAGE_EN_EXCEPTION",
                        "notification.destinataires-trop-nombreux")));
    }

    @Test
    void doitExpedierLesNotificationsEnAttenteAvecUnLienVersLaVue() {
        // Arrange
        definir(Map.of("MESSAGE_EN_EXCEPTION", List.of("echanges@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "MESSAGE_EN_EXCEPTION"));

        // Act
        int traitees = expedition(ExpediteurCourriel.Resultat.ENVOYE).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(traitees).isEqualTo(1);
        assertThat(envoyes).containsExactly(new CourrielVue("echanges@exemple.ca", "Sujet MESSAGE_EN_EXCEPTION",
                "https://vinafood.exemple.test/administration/integration"));
        assertThat(lister()).singleElement().satisfies(vue -> assertThat(vue.statut()).isEqualTo("ENVOYEE"));
    }

    @Test
    void doitRetenterUnEchecPassagerPuisMarquerEnEchecALaTroisieme() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("vinafood@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));
        ExpedierNotificationsGestionnaire enPanne = expedition(ExpediteurCourriel.Resultat.ECHEC_PASSAGER);
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));

        // Act
        enPanne.traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.statut()).isEqualTo("ECHEC");
            assertThat(vue.tentatives()).isEqualTo(3);
            assertThat(vue.motif()).contains("echec-passager");
        });
        assertThat(enPanne.traiter(new ExpedierNotificationsCommande(locataire))).isZero();
    }

    @Test
    void doitMarquerEnEchecSansRepriseQuandLeCanalNEstPasConfigure() {
        // Arrange
        definir(Map.of("ALERTE_PORTEUR", List.of("vinafood@exemple.ca")));
        preparation().traiter(new PreparerNotificationsCommande(locataire, "ALERTE_PORTEUR"));

        // Act
        expedition(ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.statut()).isEqualTo("ECHEC");
            assertThat(vue.tentatives()).isEqualTo(1);
            assertThat(vue.motif()).contains("canal-non-configure");
        });
    }

    @Test
    void doitSignalerLEchecDefinitifDUnAvisReference() {
        // Arrange
        UUID commande = UUID.randomUUID();
        adresser(AdresserNotificationCommande.referencee(locataire, "AVENANT_DE_COMMANDE", "commandes@fournisseur-fictif.example",
                new ReferenceAvis(commande, 2)));
        List<AvisEnEchecVue> echecs = new ArrayList<>();
        ExpedierNotificationsGestionnaire suivie = new ExpedierNotificationsGestionnaire(notifications, redaction,
                courriel -> ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE, new ExpedierNotificationsGestionnaire.Services(
                NotificationFabrique.horloge(), (tenant, avis) -> echecs.add(avis)));

        // Act
        suivie.traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(echecs).containsExactly(new AvisEnEchecVue("AVENANT_DE_COMMANDE", commande, 2, NotificationFabrique.MAINTENANT));
    }

    @Test
    void doitTaireLEchecDUnAvisSansReference() {
        // Arrange
        adresser(new AdresserNotificationCommande(locataire, "COMMANDE_ANNULEE", "commandes@fournisseur-fictif.example"));
        List<AvisEnEchecVue> echecs = new ArrayList<>();
        ExpedierNotificationsGestionnaire suivie = new ExpedierNotificationsGestionnaire(notifications, redaction,
                courriel -> ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE, new ExpedierNotificationsGestionnaire.Services(
                NotificationFabrique.horloge(), (tenant, avis) -> echecs.add(avis)));

        // Act
        suivie.traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(echecs).isEmpty();
        assertThat(lister()).singleElement().satisfies(vue -> assertThat(vue.statut()).isEqualTo("ECHEC"));
    }

    @Test
    void doitIgnorerLEchecDUnAvisReferenceSansSuivi() {
        // Arrange
        adresser(AdresserNotificationCommande.referencee(locataire, "BON_DE_COMMANDE", "commandes@fournisseur-fictif.example",
                new ReferenceAvis(UUID.randomUUID(), 0)));

        // Act
        int traitees = expedition(ExpediteurCourriel.Resultat.CANAL_NON_CONFIGURE).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(traitees).isOne();
        assertThat(lister()).singleElement().satisfies(vue -> assertThat(vue.statut()).isEqualTo("ECHEC"));
    }

    private void adresser(AdresserNotificationCommande commande) {
        new AdresserNotificationGestionnaire(notifications, UUID::randomUUID, NotificationFabrique.horloge()).traiter(commande);
    }

    private void definir(Map<String, List<String>> parType) {
        new DefinirDestinatairesGestionnaire(destinataires).traiter(new DefinirDestinatairesCommande(locataire, parType, ACTEUR));
    }

    private PreparerNotificationsGestionnaire preparation() {
        return new PreparerNotificationsGestionnaire(destinataires, notifications, UUID::randomUUID, NotificationFabrique.horloge());
    }

    private ExpedierNotificationsGestionnaire expedition(ExpediteurCourriel.Resultat resultat) {
        return new ExpedierNotificationsGestionnaire(notifications, redaction, courriel -> {
            envoyes.add(courriel);
            return resultat;
        }, NotificationFabrique.horloge());
    }

    private List<NotificationVue> lister() {
        return new ListerNotificationsGestionnaire(notifications).traiter(new ListerNotificationsRequete(locataire, new Pagination(1, 20)))
                .elements();
    }

    @Test
    void doitRedigerLeCourrielDansLaLangueChoisieParLeDestinataire() {
        // Arrange
        List<Optional<String>> langues = new ArrayList<>();
        RedactionNotification parLangue = new RedactionNotification() {
            @Override
            public CourrielVue rediger(String type, String chemin, String destinataire) {
                return new CourrielVue(destinataire, "bilingue", chemin);
            }

            @Override
            public CourrielVue rediger(String type, String chemin, String destinataire, Optional<String> langue) {
                langues.add(langue);
                return new CourrielVue(destinataire, langue.orElse("bilingue"), chemin);
            }
        };
        AdresserNotificationGestionnaire adressage = new AdresserNotificationGestionnaire(notifications, UUID::randomUUID,
                NotificationFabrique.horloge());
        adressage.traiter(new AdresserNotificationCommande(locataire, "AVIS_ALERTES", "chef@exemple.ca", Optional.of("en-CA")));
        adressage.traiter(new AdresserNotificationCommande(locataire, "AVIS_ALERTES", "gerant@exemple.ca", Optional.of("xx-XX")));

        // Act
        new ExpedierNotificationsGestionnaire(notifications, parLangue, courriel -> {
            envoyes.add(courriel);
            return ExpediteurCourriel.Resultat.ENVOYE;
        }, NotificationFabrique.horloge()).traiter(new ExpedierNotificationsCommande(locataire));

        // Assert
        assertThat(langues).containsExactlyInAnyOrder(Optional.of("en-CA"), Optional.empty());
        assertThat(envoyes).extracting(CourrielVue::sujet).containsExactlyInAnyOrder("en-CA", "bilingue");
        assertThat(envoyes).extracting(CourrielVue::corps).containsOnly("/alertes#mes-avis");
    }

    @Test
    void doitRedigerBilingueUneRedactionQuiNeConnaitPasLesLangues() {
        // Act
        CourrielVue courriel = redaction.rediger("AVIS_ALERTES", "/alertes#mes-avis", "chef@exemple.ca", Optional.of("en-CA"));

        // Assert
        assertThat(courriel).isEqualTo(new CourrielVue("chef@exemple.ca", "Sujet AVIS_ALERTES", "https://vinafood.exemple.test/alertes#mes-avis"));
    }
}
