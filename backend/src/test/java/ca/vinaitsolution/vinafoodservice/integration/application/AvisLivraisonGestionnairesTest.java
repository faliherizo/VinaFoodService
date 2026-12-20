package ca.vinaitsolution.vinafoodservice.integration.application;

import java.time.LocalDate;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur.AvisLivraisonPubliesAdaptateur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAviseeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisCommandeRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.RecevoirAvisCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.RecevoirAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CommandesAttendues;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LectureAvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.ListerAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.service.AuthentificationAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.RapprochementAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisRecuVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAttendueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcartVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneCommandeeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.SignatureAvisVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.AvisNonAuthentifie;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.CommandeNonRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEcart;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesMemoire;
import ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Avis de livraison (EF-41, ADR 0158) : authentifiés par fournisseur (tenant actif, connecteur qui reçoit les avis, horodatage récent,
 * signature), lus, rattachés à leur commande, comparés, idempotents par numéro ; consultés dans la portée de sites de la personne.
 */
class AvisLivraisonGestionnairesTest {

    private static final String SIGNATURE = "sha256=essai";
    private static final byte[] CORPS = "{}".getBytes(StandardCharsets.UTF_8);

    private final EchangesEssai essai = new EchangesEssai();
    private final LocataireId locataire = EchangesFabrique.locataire();
    private final FournisseurId fournisseur = essai.fournisseurConnu();
    private final UUID site = UUID.randomUUID();
    private final UUID commande = UUID.randomUUID();
    private ContenuAvis contenu = EchangesFabrique.contenu("ASN-1", EchangesFabrique.ligne("DN-1", "3"),
            EchangesFabrique.ligne("DN-2", "1"));
    private Optional<CommandeAttendueVue> attendue = Optional.of(new CommandeAttendueVue(commande, EchangesFabrique.NUMERO_COMMANDE,
            site, List.of(new LigneCommandeeVue("DN-1", "Riz", "Sac 10 kg", new BigDecimal("3")),
            new LigneCommandeeVue("DN-3", "Beurre", "Caisse", BigDecimal.ONE))));

    private Connecteur connecte(Capacite... capacites) {
        Connecteur connecteur = EchangesFabrique.connecteur(locataire, fournisseur, "rest-json", Set.of(capacites));
        essai.memoire.enregistrer(connecteur, VersionAgregat.INITIALE);
        return connecteur;
    }

    private CommandesAttendues commandes() {
        return (loc, recherche) -> attendue.filter(trouvee -> trouvee.numero().equals(recherche.numero()));
    }

    private RecevoirAvisGestionnaire recevoir(LectureAvisLivraison lecture) {
        AuthentificationAvis authentification = new AuthentificationAvis(new RegistreLocatairesFixe(Set.of(locataire)), essai.memoire,
                (connecteur, horodatage, signature, corps) -> SIGNATURE.equals(signature), essai.horloge);
        return new RecevoirAvisGestionnaire(authentification, new RecevoirAvisGestionnaire.Sources(lecture, commandes(),
                new RapprochementAvis(commandes())), new RecevoirAvisGestionnaire.Ecriture(essai.memoire, essai.suivi(), UUID::randomUUID,
                essai.horloge));
    }

    private RecevoirAvisGestionnaire recevoir() {
        return recevoir(corps -> contenu);
    }

    private RecevoirAvisCommande commande(String locataireTexte, String fournisseurTexte, String horodatage, String signature) {
        return new RecevoirAvisCommande(Optional.ofNullable(locataireTexte), new SignatureAvisVue(Optional.ofNullable(fournisseurTexte),
                Optional.ofNullable(horodatage), Optional.ofNullable(signature)), CORPS);
    }

    private RecevoirAvisCommande signee() {
        return commande(locataire.valeur().toString(), fournisseur.valeur().toString(),
                Long.toString(EchangesFabrique.LE.getEpochSecond()), SIGNATURE);
    }

    private RecevoirAvisCommande defectueuse(String defaut) {
        return switch (defaut) {
            case "locataire" -> commande("pas-un-uuid", fournisseur.valeur().toString(), "1", SIGNATURE);
            case "fournisseur" -> commande(locataire.valeur().toString(), null, "1", SIGNATURE);
            case "horodatage" -> commande(locataire.valeur().toString(), fournisseur.valeur().toString(),
                    Long.toString(EchangesFabrique.LE.getEpochSecond() - 301), SIGNATURE);
            case "signature" -> commande(locataire.valeur().toString(), fournisseur.valeur().toString(),
                    Long.toString(EchangesFabrique.LE.getEpochSecond()), null);
            case "inconnu" -> commande(locataire.valeur().toString(), UUID.randomUUID().toString(),
                    Long.toString(EchangesFabrique.LE.getEpochSecond()), SIGNATURE);
            default -> commande(locataire.valeur().toString(), fournisseur.valeur().toString(), "maintenant", SIGNATURE);
        };
    }

    private AvisLivraison recu() {
        AvisLivraison avis = new AvisLivraison(new AvisLivraisonId(UUID.randomUUID()), locataire, new AvisLivraison.Rattachement(
                fournisseur, commande, site), contenu, EchangesFabrique.LE);
        essai.memoire.ajouter(avis);
        return avis;
    }

    private LireAvisGestionnaire lire() {
        return new LireAvisGestionnaire(essai.memoire, new RapprochementAvis(commandes()), essai.portee());
    }

    @Test
    void doitRecevoirRattacherEtComparerUnAvisSigne() {
        // Arrange
        connecte(Capacite.AVIS);

        // Act
        AvisRecuVue recu = recevoir().traiter(signee());

        // Assert
        assertThat(List.of(recu.conforme(), recu.ecarts(), recu.dejaRecu(), essai.memoire.charger(locataire,
                new AvisLivraisonId(recu.id())).orElseThrow().rattachement().site())).containsExactly(false, 2, false, site);
    }

    @Test
    void doitJournaliserLaReceptionAvecSesEcartsSansContenu() {
        // Arrange
        connecte(Capacite.AVIS);

        // Act
        recevoir().traiter(signee());

        // Assert
        assertThat(essai.memoire.journal()).singleElement().extracting(Echange::resume)
                .isEqualTo(new Echange.Resume(2, 0, Optional.of("integration.echanges.avis-ecarts"), Optional.of("ASN-1")));
    }

    @Test
    void doitAccuserConformeUnAvisSansEcart() {
        // Arrange
        connecte(Capacite.AVIS);
        contenu = EchangesFabrique.contenu("ASN-2", EchangesFabrique.ligne("DN-1", "3"), EchangesFabrique.ligne("DN-3", "1"));

        // Act
        AvisRecuVue recu = recevoir().traiter(signee());

        // Assert
        assertThat(List.of(recu.conforme(), recu.ecarts(), essai.memoire.journal().getFirst().resume().code()))
                .containsExactly(true, 0, Optional.empty());
    }

    @Test
    void doitRendreLeMemeAccuseAuRejeuDUnAvis() {
        // Arrange
        connecte(Capacite.AVIS);
        AvisRecuVue premier = recevoir().traiter(signee());

        // Act
        AvisRecuVue rejeu = recevoir().traiter(signee());

        // Assert
        assertThat(List.of(rejeu.id(), rejeu.dejaRecu(), essai.memoire.journal().size())).containsExactly(premier.id(), true, 1);
    }

    @Test
    void doitRefuserEtJournaliserUnAvisDontLaCommandeEstInconnue() {
        // Arrange
        connecte(Capacite.AVIS);
        attendue = Optional.empty();
        RecevoirAvisGestionnaire gestionnaire = recevoir();
        RecevoirAvisCommande signee = signee();

        // Act & Assert
        assertThatExceptionOfType(CommandeNonRattachee.class).isThrownBy(() -> gestionnaire.traiter(signee))
                .satisfies(refus -> assertThat(essai.memoire.journal().getFirst().nature().resultat()).isEqualTo(ResultatEchange.REFUSE));
    }

    @Test
    void doitRefuserEtJournaliserUnCorpsIllisible() {
        // Arrange
        connecte(Capacite.AVIS);
        RecevoirAvisGestionnaire gestionnaire = recevoir(corps -> {
            throw ValidationEchouee.surLeChamp("corps", "integration.echanges.avis-illisible");
        });
        RecevoirAvisCommande signee = signee();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire.traiter(signee))
                .satisfies(refus -> assertThat(essai.memoire.journal().getFirst().resume().code())
                        .contains("integration.echanges.avis-illisible"));
    }

    @Test
    void doitRefuserUnTenantInactifOuIllisible() {
        // Arrange
        connecte(Capacite.AVIS);
        RecevoirAvisGestionnaire gestionnaire = recevoir();
        String horodatage = Long.toString(EchangesFabrique.LE.getEpochSecond());

        // Act & Assert
        assertThatExceptionOfType(AvisNonAuthentifie.class).isThrownBy(() -> gestionnaire.traiter(commande(UUID.randomUUID().toString(),
                fournisseur.valeur().toString(), horodatage, SIGNATURE)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"locataire", "fournisseur", "horodatage", "signature", "inconnu", "illisible"})
    void doitRefuserToutAvisMalAuthentifie(String defaut) {
        // Arrange
        connecte(Capacite.AVIS);
        RecevoirAvisGestionnaire gestionnaire = recevoir();
        RecevoirAvisCommande commande = defectueuse(defaut);

        // Act & Assert
        assertThatExceptionOfType(AvisNonAuthentifie.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserUneSignatureInvalide() {
        // Arrange
        connecte(Capacite.AVIS);
        RecevoirAvisGestionnaire gestionnaire = recevoir();
        RecevoirAvisCommande commande = commande(locataire.valeur().toString(), fournisseur.valeur().toString(),
                Long.toString(EchangesFabrique.LE.getEpochSecond() + 300), "sha256=autre");

        // Act & Assert
        assertThatExceptionOfType(AvisNonAuthentifie.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitRefuserUnFournisseurDontLeConnecteurNeRecoitPasLesAvis() {
        // Arrange
        connecte(Capacite.BONS);
        RecevoirAvisGestionnaire gestionnaire = recevoir();
        RecevoirAvisCommande signee = signee();

        // Act & Assert
        assertThatExceptionOfType(AvisNonAuthentifie.class).isThrownBy(() -> gestionnaire.traiter(signee));
    }

    @Test
    void doitPresenterLAvisCompareASaCommande() {
        // Arrange
        AvisLivraison avis = recu();

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).get().satisfies(vue -> assertThat(vue.ecarts()).extracting(EcartVue::type, EcartVue::difference)
                .containsExactly(tuple("CONFORME", BigDecimal.ZERO),
                        tuple("NON_COMMANDE", BigDecimal.ONE),
                        tuple("MANQUANT", BigDecimal.ONE.negate())));
    }

    @Test
    void doitTraiterCommeNonCommandeesLesLignesDUneCommandeDevenueIntrouvable() {
        // Arrange
        AvisLivraison avis = recu();
        attendue = Optional.empty();

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).get().extracting(AvisDetailVue::ecarts).asInstanceOf(InstanceOfAssertFactories.LIST)
                .extracting("type").containsOnly(TypeEcart.NON_COMMANDE.name());
    }

    @Test
    void doitPublierALaReceptionLeDernierAvisDeLaCommandeAvecSaTracabilite() {
        // Arrange
        // Aucune permission integration : la réception ne demande que des commandes qu'elle voit déjà.
        contenu = EchangesFabrique.contenu("ASN-1", EchangesFabrique.tracee("DN-1", "2", "L-2611", LocalDate.of(2027, 1, 15)));
        recu();
        essai.restreindre("integration.lire");
        essai.restreindre("integration.avis.lire", UUID.randomUUID());
        AvisLivraisonPublies publies = new AvisLivraisonPubliesAdaptateur(new LireAvisCommandeGestionnaire(essai.memoire,
                new RapprochementAvis(commandes())));

        // Act
        Optional<AvisDetailVue> detail = publies.dernierPourCommande(locataire, new CommandeAviseeVue(commande));

        // Assert
        assertThat(detail).get().satisfies(vue -> assertThat(List.of(vue.avis().numero(), vue.conforme(), vue.ecarts().getFirst().type(),
                vue.ecarts().getFirst().annoncee().orElseThrow().lot(), vue.ecarts().getFirst().annoncee().orElseThrow().peremption()))
                .containsExactly("ASN-1", false, "QUANTITE", Optional.of("L-2611"), Optional.of(LocalDate.of(2027, 1, 15))));
    }

    @Test
    void doitNeRienPublierPourUneCommandeSansAvis() {
        // Arrange
        recu();
        LireAvisCommandeGestionnaire gestionnaire = new LireAvisCommandeGestionnaire(essai.memoire, new RapprochementAvis(commandes()));

        // Act
        Optional<AvisDetailVue> detail = gestionnaire.traiter(new LireAvisCommandeRequete(locataire,
                new CommandeRattachee(UUID.randomUUID())));

        // Assert
        assertThat(detail).isEmpty();
    }

    @Test
    void doitTaireLAvisDUnSiteHorsDeLaPortee() {
        // Arrange
        AvisLivraison avis = recu();
        essai.restreindre("integration.lire");
        essai.restreindre("integration.avis.lire", UUID.randomUUID());

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).isEmpty();
    }

    @Test
    void doitMontrerLAvisDUnSiteDeLaPorteeDesAvis() {
        // Arrange
        AvisLivraison avis = recu();
        essai.restreindre("integration.lire");
        essai.restreindre("integration.avis.lire", site);

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).get().extracting(vue -> vue.avis().commande().numero()).isEqualTo(EchangesFabrique.NUMERO_COMMANDE);
    }

    @Test
    void doitListerLesAvisDansLaPorteeEtParCommande() {
        // Arrange
        recu();
        essai.restreindre("integration.lire", site);
        essai.restreindre("integration.avis.lire");
        ListerAvisGestionnaire gestionnaire = new ListerAvisGestionnaire(essai.memoire, essai.portee());

        // Act
        Page<AvisResumeVue> page = gestionnaire.traiter(new ListerAvisRequete(locataire, Optional.of(EchangesFabrique.NUMERO_COMMANDE),
                EchangesEssai.PREMIERE));

        // Assert
        assertThat(page.elements()).extracting(AvisResumeVue::numero).containsExactly("ASN-1");
    }

    @Test
    void doitAccuserDejaRecuUnAvisAjouteEntreTempsParUneAutreInstance() {
        // Arrange
        connecte(Capacite.AVIS);
        AvisLivraison concurrent = recu();
        EchangesMemoire course = new EchangesMemoire() {
            private boolean premiere = true;

            @Override
            public Optional<AvisLivraison> parNumero(LocataireId loc, FournisseurId emetteur, NumeroAvis numero) {
                boolean cachee = premiere;
                premiere = false;
                return cachee ? Optional.empty() : Optional.of(concurrent);
            }

            @Override
            public boolean ajouter(AvisLivraison avis) {
                return false;
            }
        };
        course.enregistrer(essai.memoire.charger(locataire, fournisseur).orElseThrow(), VersionAgregat.INITIALE);
        AuthentificationAvis authentification = new AuthentificationAvis(new RegistreLocatairesFixe(Set.of(locataire)), course,
                (connecteur, horodatage, signature, corps) -> true, essai.horloge);
        RecevoirAvisGestionnaire gestionnaire = new RecevoirAvisGestionnaire(authentification, new RecevoirAvisGestionnaire.Sources(
                corps -> contenu, commandes(), new RapprochementAvis(commandes())), new RecevoirAvisGestionnaire.Ecriture(course,
                essai.suivi(), UUID::randomUUID, essai.horloge));

        // Act
        AvisRecuVue accuse = gestionnaire.traiter(signee());

        // Assert
        assertThat(List.of(accuse.id(), accuse.dejaRecu())).containsExactly(concurrent.id().valeur(), true);
    }

    @Test
    void doitMontrerTousLesAvisQuandLaLectureVautSurToutLeTenant() {
        // Arrange
        AvisLivraison avis = recu();
        essai.restreindre("integration.avis.lire");

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).isPresent();
    }

    @Test
    void doitMontrerTousLesAvisQuandLaLectureDesAvisVautSurToutLeTenant() {
        // Arrange
        AvisLivraison avis = recu();
        essai.restreindre("integration.lire", UUID.randomUUID());

        // Act
        Optional<AvisDetailVue> detail = lire().traiter(new LireAvisRequete(locataire, avis.id()));

        // Assert
        assertThat(detail).isPresent();
    }
}
