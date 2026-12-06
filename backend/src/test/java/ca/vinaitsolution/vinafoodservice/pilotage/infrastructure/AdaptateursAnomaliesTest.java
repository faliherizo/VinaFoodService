package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SaisiePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.audit.adaptateur.SaisiesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.prevision.adaptateur.PresencesReellesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur.PortionsServiesPilotageAdaptateur;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PresenceReellePublieeVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.PortionsServiesPubliees;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PortionServieVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Couches anticorruption des détecteurs d'anomalies (VF-31, VF-34b) : chacune traduit le port publié d'un module (audit, prevision,
 * production) vers la vue de pilotage, pour tous les sites en une lecture, sans rien lire d'autre.
 */
class AdaptateursAnomaliesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID SITE = UUID.randomUUID();
    private static final UUID DINER = UUID.randomUUID();
    private static final UUID SOUPER = UUID.randomUUID();
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    @Test
    void doitAdditionnerLesPortionsServiesDesMetsDeChaqueRepasParJourPuisParRepasPourChaqueSite() {
        // Arrange
        UUID premier = DINER.compareTo(SOUPER) < 0 ? DINER : SOUPER;
        UUID second = premier.equals(DINER) ? SOUPER : DINER;
        UUID autre = UUID.randomUUID();
        List<PortionsServiesPubliees.DemandeSites> demandes = new ArrayList<>();
        PortionsServiesPilotageAdaptateur adaptateur = new PortionsServiesPilotageAdaptateur(new PortionsServiesPubliees() {
            @Override
            public List<PortionServieVue> servies(LocataireId locataire, Demande demande) {
                throw new UnsupportedOperationException("lecture d'un seul site");
            }

            @Override
            public Map<UUID, List<PortionServieVue>> serviesDesSites(LocataireId locataire, DemandeSites demande) {
                demandes.add(demande);
                return Map.of(SITE, List.of(new PortionServieVue(JOUR.plusDays(1), premier, UUID.randomUUID(), BigDecimal.ONE),
                                new PortionServieVue(JOUR, second, UUID.randomUUID(), new BigDecimal("40")),
                                new PortionServieVue(JOUR, second, UUID.randomUUID(), new BigDecimal("20.5")),
                                new PortionServieVue(JOUR, premier, UUID.randomUUID(), BigDecimal.TEN)),
                        autre, List.of(new PortionServieVue(JOUR, premier, UUID.randomUUID(), BigDecimal.TWO)));
            }
        });

        // Act
        Map<UUID, List<ValeurRepasPilotageVue>> portions = adaptateur.portions(LOCATAIRE, new CriteresJoursSites(Set.of(SITE, autre), JOUR,
                JOUR.plusDays(1)));

        // Assert
        assertThat(portions.get(SITE)).containsExactly(new ValeurRepasPilotageVue(JOUR, premier, BigDecimal.TEN),
                new ValeurRepasPilotageVue(JOUR, second, new BigDecimal("60.5")),
                new ValeurRepasPilotageVue(JOUR.plusDays(1), premier, BigDecimal.ONE));
        assertThat(portions.get(autre)).containsExactly(new ValeurRepasPilotageVue(JOUR, premier, BigDecimal.TWO));
        assertThat(demandes).containsExactly(new PortionsServiesPubliees.DemandeSites(Set.of(SITE, autre), JOUR, JOUR.plusDays(1)));
    }

    @Test
    void doitLireLesPresencesReellesDeTousLesSitesEnTexteEnUneLecture() {
        // Arrange
        List<String> demandes = new ArrayList<>();
        PresencesReellesPilotageAdaptateur adaptateur = new PresencesReellesPilotageAdaptateur((locataire, sites, du, au) -> {
            demandes.add(sites + " " + du + " " + au);
            return Map.of(SITE.toString(), List.of(new PresenceReellePublieeVue(JOUR, DINER, 146)));
        });

        // Act
        Map<UUID, List<ValeurRepasPilotageVue>> presences = adaptateur.presences(LOCATAIRE, new CriteresJoursSites(Set.of(SITE), JOUR,
                JOUR));

        // Assert
        assertThat(presences).containsExactly(Map.entry(SITE, List.of(new ValeurRepasPilotageVue(JOUR, DINER, BigDecimal.valueOf(146)))));
        assertThat(demandes).containsExactly("[" + SITE + "] " + JOUR + " " + JOUR);
    }

    @Test
    void doitLireLesSaisiesTraceesDeTousLesSitesSurLaFenetreEnUneLecture() {
        // Arrange
        List<SaisiesPubliees.Fenetre> fenetres = new ArrayList<>();
        SaisiesPilotageAdaptateur adaptateur = new SaisiesPilotageAdaptateur((locataire, fenetre) -> {
            fenetres.add(fenetre);
            return Map.of(SITE.toString(), List.of(new SaisiePublieeVue("prevision.presence-reelle", "objet", Optional.of(JOUR),
                    Optional.of(BigDecimal.TEN), new Acteur("chef"), LE)));
        });

        // Act
        Map<UUID, List<SaisiePilotageVue>> saisies = adaptateur.saisies(LOCATAIRE, new CriteresSaisiesPilotage(Set.of(SITE),
                LE.minusSeconds(60), LE));

        // Assert
        assertThat(saisies).containsExactly(Map.entry(SITE, List.of(new SaisiePilotageVue("prevision.presence-reelle", "objet",
                Optional.of(JOUR), Optional.of(BigDecimal.TEN), new Acteur("chef"), LE))));
        assertThat(fenetres).containsExactly(new SaisiesPubliees.Fenetre(Set.of(SITE.toString()), LE.minusSeconds(60), LE));
    }
}
