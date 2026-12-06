package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSite;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.audit.adaptateur.SaisiesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur.PresencesReellesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur.PortionsServiesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Couches anticorruption des détecteurs d'anomalies (VF-31) : chacune traduit le port publié d'un module (audit, prevision,
 * production) vers la vue de pilotage, sans rien lire d'autre.
 */
class AdaptateursAnomaliesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID SITE = UUID.randomUUID();
    private static final UUID DINER = UUID.randomUUID();
    private static final UUID SOUPER = UUID.randomUUID();
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    @Test
    void doitAdditionnerLesPortionsServiesDesMetsDeChaqueRepasParJourPuisParRepas() {
        // Arrange
        UUID premier = DINER.compareTo(SOUPER) < 0 ? DINER : SOUPER;
        UUID second = premier.equals(DINER) ? SOUPER : DINER;
        PortionsServiesPilotageAdaptateur adaptateur = new PortionsServiesPilotageAdaptateur((locataire, demande) -> List.of(
                new PortionServieVue(JOUR.plusDays(1), premier, UUID.randomUUID(), BigDecimal.ONE),
                new PortionServieVue(JOUR, second, UUID.randomUUID(), new BigDecimal("40")),
                new PortionServieVue(JOUR, second, UUID.randomUUID(), new BigDecimal("20.5")),
                new PortionServieVue(JOUR, premier, UUID.randomUUID(), BigDecimal.TEN)));

        // Act
        List<ValeurRepasPilotageVue> portions = adaptateur.portions(LOCATAIRE, new CriteresJoursSite(SITE, JOUR, JOUR.plusDays(1)));

        // Assert
        assertThat(portions).containsExactly(new ValeurRepasPilotageVue(JOUR, premier, BigDecimal.TEN),
                new ValeurRepasPilotageVue(JOUR, second, new BigDecimal("60.5")),
                new ValeurRepasPilotageVue(JOUR.plusDays(1), premier, BigDecimal.ONE));
    }

    @Test
    void doitLireLesPresencesReellesDuSiteEnTexte() {
        // Arrange
        List<String> demandes = new ArrayList<>();
        PresencesReellesPilotageAdaptateur adaptateur = new PresencesReellesPilotageAdaptateur((locataire, site, du, au) -> {
            demandes.add(site + " " + du + " " + au);
            return List.of(new PresenceReellePublieeVue(JOUR, DINER, 146));
        });

        // Act
        List<ValeurRepasPilotageVue> presences = adaptateur.presences(LOCATAIRE, new CriteresJoursSite(SITE, JOUR, JOUR));

        // Assert
        assertThat(presences).containsExactly(new ValeurRepasPilotageVue(JOUR, DINER, BigDecimal.valueOf(146)));
        assertThat(demandes).containsExactly(SITE + " " + JOUR + " " + JOUR);
    }

    @Test
    void doitLireLesSaisiesTraceesDuSiteSurLaFenetre() {
        // Arrange
        List<SaisiesPubliees.Fenetre> fenetres = new ArrayList<>();
        SaisiesPilotageAdaptateur adaptateur = new SaisiesPilotageAdaptateur((locataire, fenetre) -> {
            fenetres.add(fenetre);
            return List.of(new SaisiePublieeVue("prevision.presence-reelle", "objet", Optional.of(JOUR), Optional.of(BigDecimal.TEN),
                    new Acteur("chef"), LE));
        });

        // Act
        List<SaisiePilotageVue> saisies = adaptateur.saisies(LOCATAIRE, new CriteresSaisiesPilotage(SITE, LE.minusSeconds(60), LE));

        // Assert
        assertThat(saisies).containsExactly(new SaisiePilotageVue("prevision.presence-reelle", "objet", Optional.of(JOUR),
                Optional.of(BigDecimal.TEN), new Acteur("chef"), LE));
        assertThat(fenetres).containsExactly(new SaisiesPubliees.Fenetre(SITE.toString(), LE.minusSeconds(60), LE));
    }
}
