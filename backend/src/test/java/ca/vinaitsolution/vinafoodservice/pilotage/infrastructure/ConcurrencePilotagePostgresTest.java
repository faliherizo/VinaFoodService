package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AvisAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Garanties du pilotage sous concurrence (VF-70) : un seul avis par alerte et par destinataire, plafond de courriels tenu par personne,
 * paramètres écrits sur la version lue.
 */
class ConcurrencePilotagePostgresTest extends IntegrationPostgres {

    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final Acteur PREMIERE = new Acteur("premiere");
    private static final Acteur SECONDE = new Acteur("seconde");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private AvisAlertesRepository avis;
    @Autowired
    private AvisAlertesLecture lecture;
    @Autowired
    private CanauxCourrielAvisRepository canaux;
    @Autowired
    private ParametresAlertesRepository alertes;
    @Autowired
    private ParametresAnomaliesRepository anomalies;
    @Autowired
    private TransactionTemplate transaction;

    @Test
    void doitNEmettreQuUnAvisMalgreDeuxPassagesSimultanes() {
        // Arrange
        AvisAlerte commun = avis("A");
        AvisAlerte propreAuSecond = avis("B");

        // Act
        CompletableFuture<List<AvisAlerte>> second = simultanees(transaction, () -> avis.emettre(locataire, List.of(commun)),
                () -> avis.emettre(locataire, List.of(avis("A"), propreAuSecond)));

        // Assert
        assertThat(second.join()).containsExactly(propreAuSecond);
        assertThat(lecture.nonLus(locataire, "chef")).isEqualTo(2);
    }

    @Test
    void doitTenirLePlafondDeCourrielsParPersonneMalgreDeuxPassagesSimultanes() {
        // Arrange
        CanalCourrielAvis canal = CanalCourrielAvis.applicationSeulement(UUID.randomUUID(), locataire, "chef");
        canal.consentir(LE, LangueAvis.FR_CA);
        canaux.enregistrer(canal);

        // Act
        CompletableFuture<Boolean> second = simultanees(transaction, this::reserver, () -> transaction.execute(statut -> reserver()));

        // Assert
        assertThat(second.join()).isFalse();
        assertThat(canaux.charger(locataire, "chef").orElseThrow().etat().envois().nombre()).isEqualTo(1);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresDesParametresDesAlertes() {
        // Arrange
        UUID denree = UUID.randomUUID();

        // Act
        CompletableFuture<Boolean> seconde = simultanees(transaction, () -> configurer(PREMIERE, denree, VersionAgregat.INITIALE),
                () -> configurer(SECONDE, UUID.randomUUID(), VersionAgregat.INITIALE));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIERE.sujet()));
        assertThat(alertes.charger(locataire).orElseThrow().niveaux()).extracting(NiveauCritique::denree).containsExactly(denree);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxMisesAJourDesParametresDesAlertes() {
        // Arrange
        configurer(PREMIERE, UUID.randomUUID(), VersionAgregat.INITIALE);
        VersionAgregat lue = new VersionAgregat(1);
        UUID denree = UUID.randomUUID();

        // Act
        CompletableFuture<Boolean> seconde = simultanees(transaction, () -> configurer(PREMIERE, denree, lue),
                () -> configurer(SECONDE, UUID.randomUUID(), lue));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).withCauseInstanceOf(ModificationConcurrente.class);
        assertThat(alertes.charger(locataire).orElseThrow().niveaux()).extracting(NiveauCritique::denree).containsExactly(denree);
    }

    @Test
    void doitRefuserLaSecondeDeDeuxPremieresEcrituresDesParametresDesAnomalies() {
        // Act
        CompletableFuture<Boolean> seconde = simultanees(transaction, () -> detecter(PREMIERE), () -> detecter(SECONDE));

        // Assert
        assertThatExceptionOfType(CompletionException.class).isThrownBy(seconde::join).havingCause()
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains(PREMIERE.sujet()));
        assertThat(anomalies.charger(locataire).orElseThrow().revision().auteur()).contains(PREMIERE);
    }

    /** Un seul envoi permis par jour : vrai si ce passage l'obtient. */
    private boolean reserver() {
        CanalCourrielAvis canal = canaux.consentisPourEnvoi(locataire, Set.of("chef")).getFirst();
        boolean reserve = canal.reserverEnvoi(LE, new PlafondCourrielsAvis(1)).isPresent();
        canaux.enregistrer(canal);
        return reserve;
    }

    private boolean configurer(Acteur auteur, UUID denree, VersionAgregat lue) {
        ParametresAlertes parametres = alertes.charger(locataire).orElseGet(() -> ParametresAlertes.parDefaut(locataire));
        parametres.remplacer(ParametresAlertes.Configuration.saisie(List.of(new ReglageAlerte(TypeAlerte.ECART, false, 15)),
                List.of(new NiveauCritique(denree, Optional.empty(), BigDecimal.TEN))), new Modification(lue, auteur, LE));
        alertes.enregistrer(parametres, lue);
        return true;
    }

    private boolean detecter(Acteur auteur) {
        ParametresAnomalies parametres = ParametresAnomalies.parDefaut(locataire);
        parametres.remplacer(Map.of(), new Modification(VersionAgregat.INITIALE, auteur, LE));
        anomalies.enregistrer(parametres, VersionAgregat.INITIALE);
        return true;
    }

    private static AvisAlerte avis(String cle) {
        return new AvisAlerte(UUID.randomUUID(), "chef", new AvisAlerte.Objet(cle, TypeAlerte.SURPLUS, UUID.randomUUID()), LE,
                Optional.empty());
    }
}
