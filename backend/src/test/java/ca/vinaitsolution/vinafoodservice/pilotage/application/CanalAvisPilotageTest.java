package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AviserParCourrielCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.ChoisirCanalAvisCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.FixerPlafondCourrielsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.AviserParCourrielGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.ChoisirCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.FixerPlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MonCanalAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.PlafondCourrielsRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LireMonCanalAvisGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.LirePlafondCourrielsGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CanalAvisVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PlafondCourrielsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AdresseCourrielInconnue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.CanauxCourrielAvisMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Canal courriel des avis d'alertes (VF-59, ADR 0186) : consentement explicite et adresse nominative exigés, retrait, résumé par
 * passage aux seules personnes consentantes sous le plafond du tenant, plafond réservé à la configuration sur tout le tenant.
 */
class CanalAvisPilotageTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur CHEF = new Acteur("chef");
    private static final Acteur GERANT = new Acteur("gerant");

    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-12-20T15:00:00Z"));
    private final CanauxCourrielAvisMemoire canaux = new CanauxCourrielAvisMemoire();
    private final Map<String, String> adresses = new HashMap<>(Map.of("chef", "chef@exemple.ca", "gerant", "gerant@exemple.ca"));
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final Map<String, Optional<Set<UUID>>> permissions = new HashMap<>(Map.of("pilotage.alertes.configurer", Optional.empty()));

    @Test
    void doitConsentirAuCourrielDansMaLangue() {
        // Act
        choisir(CHEF, true, true, "en-CA");

        // Assert
        CanalAvisVue vue = lire(CHEF);
        assertThat(vue.courriel()).isTrue();
        assertThat(vue.adresse()).contains("chef@exemple.ca");
        assertThat(vue.consentiLe()).contains(horloge.maintenant());
        assertThat(vue.langue()).isEqualTo("en-CA");
        assertThat(vue.plafondQuotidien()).isEqualTo(PlafondCourrielsAvis.DEFAUT);
    }

    @Test
    void doitRendreLeCanalDUnePersonneQuiNAJamaisChoisi() {
        // Arrange
        adresses.remove("chef");

        // Act
        CanalAvisVue vue = lire(CHEF);

        // Assert
        assertThat(vue).isEqualTo(new CanalAvisVue(Optional.empty(), Optional.empty(), Optional.empty(), "fr-CA", PlafondCourrielsAvis.DEFAUT));
        assertThat(vue.courriel()).isFalse();
    }

    @Test
    void doitConsentirEnFrancaisSansLangueDemandee() {
        // Act
        choisir(CHEF, true, true, null);

        // Assert
        assertThat(lire(CHEF).langue()).isEqualTo("fr-CA");
    }

    @Test
    void doitRetirerMonConsentement() {
        // Arrange
        choisir(CHEF, true, true, "fr-CA");
        horloge.avancer(Duration.ofMinutes(5));

        // Act
        choisir(CHEF, false, null, null);

        // Assert
        CanalAvisVue vue = lire(CHEF);
        assertThat(vue.courriel()).isFalse();
        assertThat(vue.retireLe()).contains(horloge.maintenant());
    }

    @Test
    void doitNeRienEnregistrerQuandJeRenonceSansAvoirConsenti() {
        // Act
        choisir(CHEF, false, false, null);

        // Assert
        assertThat(canaux.charger(LOCATAIRE, "chef")).isEmpty();
    }

    @ParameterizedTest(name = "courriel={0}, consentement={1}, langue={2}")
    @MethodSource("choixIncomplets")
    void doitExigerLeChoixLeConsentementEtUneLangueConnue(Boolean courriel, Boolean consentement, String langue, ErreurChamp attendue) {
        // Act
        Throwable refus = catchThrowable(() -> choisir(CHEF, courriel, consentement, langue));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, echec -> assertThat(echec.erreurs()).containsExactly(attendue));
        assertThat(canaux.charger(LOCATAIRE, "chef")).isEmpty();
    }

    static Stream<Arguments> choixIncomplets() {
        return Stream.of(
                Arguments.of(null, true, null, new ErreurChamp("courriel", "pilotage.avis.courriel.choix-requis")),
                Arguments.of(true, null, null, new ErreurChamp("consentement", "pilotage.avis.courriel.consentement-requis")),
                Arguments.of(true, false, null, new ErreurChamp("consentement", "pilotage.avis.courriel.consentement-requis")),
                Arguments.of(true, true, "es-MX", new ErreurChamp("langue", "pilotage.avis.courriel.langue-inconnue")));
    }

    @Test
    void doitRefuserLeCourrielSansAdresseNominative() {
        // Arrange
        adresses.remove("chef");

        // Act
        Throwable refus = catchThrowable(() -> choisir(CHEF, true, true, "fr-CA"));

        // Assert
        assertThat(refus).isInstanceOf(AdresseCourrielInconnue.class);
        assertThat(canaux.charger(LOCATAIRE, "chef")).isEmpty();
    }

    @Test
    void doitEnvoyerUnSeulResumeAuxSeulesPersonnesConsentantes() {
        // Arrange
        choisir(CHEF, true, true, "en-CA");

        // Act
        int envoyes = aviser("chef", "gerant", "cuisinier");

        // Assert
        assertThat(envoyes).isEqualTo(1);
        assertThat(publies).containsExactly(new CourrielsAvisDemandes(LOCATAIRE, List.of(new CourrielsAvisDemandes.Envoi("chef@exemple.ca",
                "en-CA"))));
    }

    @Test
    void doitTaireUnePersonneDontLeCompteNAPlusDAdresse() {
        // Arrange
        choisir(CHEF, true, true, "fr-CA");
        adresses.remove("chef");

        // Act
        int envoyes = aviser("chef");

        // Assert
        assertThat(envoyes).isZero();
        assertThat(publies).isEmpty();
        assertThat(canaux.charger(LOCATAIRE, "chef").orElseThrow().etat().envois().nombre()).isZero();
    }

    @Test
    void doitRespecterLePlafondDuTenant() {
        // Arrange
        choisir(CHEF, true, true, "fr-CA");
        choisir(GERANT, true, true, "fr-CA");
        fixer(1);
        aviser("chef");
        horloge.avancer(Duration.ofMinutes(15));

        // Act
        int plafonne = aviser("chef", "gerant");

        // Assert
        assertThat(plafonne).isEqualTo(1);
        assertThat(publies).hasSize(2);
        assertThat(((CourrielsAvisDemandes) publies.getLast()).envois()).extracting(CourrielsAvisDemandes.Envoi::adresse)
                .containsExactly("gerant@exemple.ca");
    }

    @Test
    void doitRouvrirLaPeriodeVingtQuatreHeuresApresLePremierEnvoi() {
        // Arrange
        choisir(CHEF, true, true, "fr-CA");
        fixer(1);
        aviser("chef");
        horloge.avancer(Duration.ofHours(24));

        // Act
        int rouvert = aviser("chef");

        // Assert
        assertThat(rouvert).isEqualTo(1);
        assertThat(publies).hasSize(2);
    }

    @Test
    void doitNeRienFaireSansDestinataire() {
        // Act
        int envoyes = aviser();

        // Assert
        assertThat(envoyes).isZero();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitNeRienFaireSansConsentement() {
        // Act
        int envoyes = aviser("chef");

        // Assert
        assertThat(envoyes).isZero();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitFixerEtRelireLePlafondDuTenant() {
        // Act
        fixer(6);

        // Assert
        assertThat(new LirePlafondCourrielsGestionnaire(canaux).traiter(new PlafondCourrielsRequete(LOCATAIRE)))
                .isEqualTo(new PlafondCourrielsVue(6, 1, 24));
        assertThat(lire(CHEF).plafondQuotidien()).isEqualTo(6);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 25})
    void doitRefuserUnPlafondAbsentOuHorsBornes(Integer plafond) {
        // Act
        Throwable refus = catchThrowable(() -> fixer(plafond));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ValidationEchouee.class, echec -> assertThat(echec.erreurs())
                .containsExactly(new ErreurChamp("plafondQuotidien", "pilotage.avis.courriel.plafond-hors-bornes")));
    }

    @Test
    void doitRefuserLePlafondAUneConfigurationLimiteeAUnSite() {
        // Arrange
        permissions.put("pilotage.alertes.configurer", Optional.of(Set.of(UUID.randomUUID())));

        // Act
        Throwable refus = catchThrowable(() -> fixer(3));

        // Assert
        assertThat(refus).isInstanceOf(ParametresAlertesHorsPortee.class);
        assertThat(canaux.plafond(LOCATAIRE)).isEqualTo(PlafondCourrielsAvis.parDefaut());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("messagesIncomplets")
    void doitRefuserDesMessagesIncomplets(String cas, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().as(cas).isThrownBy(construction);
    }

    static Stream<Arguments> messagesIncomplets() {
        ChoisirCanalAvisCommande.Choix choix = new ChoisirCanalAvisCommande.Choix(true, true, null);
        return Stream.of(
                Arguments.of("choix sans tenant", (ThrowingCallable) () -> new ChoisirCanalAvisCommande(null, CHEF, choix)),
                Arguments.of("choix sans personne", (ThrowingCallable) () -> new ChoisirCanalAvisCommande(LOCATAIRE, null, choix)),
                Arguments.of("choix vide", (ThrowingCallable) () -> new ChoisirCanalAvisCommande(LOCATAIRE, CHEF, null)),
                Arguments.of("avis sans tenant", (ThrowingCallable) () -> new AviserParCourrielCommande(null, Set.of())),
                Arguments.of("plafond sans tenant", (ThrowingCallable) () -> new FixerPlafondCourrielsCommande(null, 1, CHEF)),
                Arguments.of("plafond sans auteur", (ThrowingCallable) () -> new FixerPlafondCourrielsCommande(LOCATAIRE, 1, null)),
                Arguments.of("canal lu sans tenant", (ThrowingCallable) () -> new MonCanalAvisRequete(null, CHEF)),
                Arguments.of("canal lu sans personne", (ThrowingCallable) () -> new MonCanalAvisRequete(LOCATAIRE, null)),
                Arguments.of("plafond lu sans tenant", (ThrowingCallable) () -> new PlafondCourrielsRequete(null)),
                Arguments.of("vue sans adresse", (ThrowingCallable) () -> new CanalAvisVue(null, Optional.empty(), Optional.empty(), "fr-CA", 4)),
                Arguments.of("vue sans consentement", (ThrowingCallable) () -> new CanalAvisVue(Optional.empty(), null, Optional.empty(), "fr-CA",
                        4)),
                Arguments.of("vue sans retrait", (ThrowingCallable) () -> new CanalAvisVue(Optional.empty(), Optional.empty(), null, "fr-CA", 4)),
                Arguments.of("vue sans langue", (ThrowingCallable) () -> new CanalAvisVue(Optional.empty(), Optional.empty(), Optional.empty(), null,
                        4)));
    }

    private void choisir(Acteur personne, Boolean courriel, Boolean consentement, String langue) {
        new ChoisirCanalAvisGestionnaire(canaux, courriels(), UUID::randomUUID, horloge).traiter(new ChoisirCanalAvisCommande(LOCATAIRE,
                personne, new ChoisirCanalAvisCommande.Choix(courriel, consentement, langue)));
    }

    private CanalAvisVue lire(Acteur personne) {
        return new LireMonCanalAvisGestionnaire(canaux, courriels()).traiter(new MonCanalAvisRequete(LOCATAIRE, personne));
    }

    private int aviser(String... destinataires) {
        return new AviserParCourrielGestionnaire(canaux, courriels(), horloge, publies::add).traiter(new AviserParCourrielCommande(LOCATAIRE,
                Set.of(destinataires)));
    }

    private void fixer(Integer plafond) {
        new FixerPlafondCourrielsGestionnaire(canaux, permission -> permissions.getOrDefault(permission, Optional.of(Set.of())), horloge)
                .traiter(new FixerPlafondCourrielsCommande(LOCATAIRE, plafond, new Acteur("admin")));
    }

    private CourrielsNominatifs courriels() {
        return new CourrielsNominatifs() {
            @Override
            public Optional<String> courriel(LocataireId locataire, Acteur acteur) {
                return Optional.ofNullable(adresses.get(acteur.sujet()));
            }

            @Override
            public Map<String, String> courriels(LocataireId locataire, Set<String> sujets) {
                return adresses.entrySet().stream().filter(adresse -> sujets.contains(adresse.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            }
        };
    }
}
