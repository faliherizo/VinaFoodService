package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AnalyseFaussee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.export.adaptateur.RenduAnomaliesAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mise en forme des anomalies filtrées (VF-83) : contexte des critères, une ligne par anomalie avec ses facteurs et ses analyses
 * faussées, libellés dans la langue demandée, cellules neutralisées contre l'injection de formule, critères absents.
 */
class RenduAnomaliesAdaptateurTest {

    private static final LocalDate DEPUIS = LocalDate.of(2026, 11, 22);
    /** Marque d'ordre des octets UTF-8 en tête du fichier (Excel reconnaît l'encodage). */
    private static final String MARQUE = "\uFEFF";
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 4);

    private final RenduAnomaliesAdaptateur rendu = new RenduAnomaliesAdaptateur(messages());
    private final UUID camp = UUID.randomUUID();

    @Test
    void doitRendreLeContexteEtUneLigneParAnomalieEnFrancais() {
        // Arrange
        AnomaliesFiltreesVue vue = new AnomaliesFiltreesVue(new AnomaliesFiltreesVue.Criteres(Optional.of(camp),
                Optional.of(TypeAnomalie.SAISIE_INCOHERENTE), Optional.of(EtatAnomalie.EXCLUE), DEPUIS), List.of(incoherence()), 3,
                List.of(new SitePilotageVue(camp, "Camp Lac-Vert")), Set.of("portions-hors-norme", "corrections-repetees"));

        // Act
        String csv = new String(rendu.csv(vue, "fr-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv.lines()).contains(MARQUE + "Premier jour examiné;2026-11-22", "Site;Camp Lac-Vert", "Type;Saisie incohérente",
                "État;Exclue des calculs", "Anomalies exportées;1", "Anomalies à examiner (site et période);3",
                "Détecteurs indisponibles (anomalies non calculées);corrections-repetees, portions-hors-norme",
                "Gravité;Type;État;Site;Nature de la donnée;Donnée;Jour concerné;Pourquoi elle est signalée;Ce qu'elle peut fausser;"
                        + "Clé de l'anomalie",
                "Critique;Saisie incohérente;Exclue des calculs;Camp Lac-Vert;Production d'un repas;Dîner;2026-12-04;"
                        + "Règle : Portions servies sans présence saisie | Portions servies : 20 | INCONNU : x;"
                        + "Popularité des plats, Rapports de coûts;" + incoherence().anomalie().cle());
    }

    @Test
    void doitTraduireEnAnglaisEtEcrireLesCriteresAbsents() {
        // Arrange
        AnomaliesFiltreesVue vue = new AnomaliesFiltreesVue(new AnomaliesFiltreesVue.Criteres(Optional.empty(), Optional.empty(),
                Optional.empty(), DEPUIS), List.of(incoherence()), 1, List.of(), Set.of());

        // Act
        String csv = new String(rendu.csv(vue, "en-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv.lines()).contains(MARQUE + "First day examined;2026-11-22", "Site;All sites", "Type;All types",
                "Status;Open (to review or taken in charge)", "Unavailable detectors (anomalies not computed);None");
        assertThat(csv).contains("Critical;Inconsistent entry", "Rule: Portions served with no attendance entered");
    }

    @Test
    void doitNeutraliserLesFormulesEtNommerUnSiteHorsDeLaListeParSonIdentifiant() {
        // Arrange
        AnomalieVue piege = new AnomalieVue(new Anomalie(new Anomalie.Constat(TypeAnomalie.CORRECTIONS_REPETEES,
                GraviteAlerte.AVERTISSEMENT, "r"), camp, new Anomalie.Objet(NatureObjetAnomalie.PRESENCE, "k", "+SOMME(A1)"), JOUR,
                List.of(), Set.of()), "=HYPERLINK(\"x\")", EtatAnomalie.A_EXAMINER);
        AnomaliesFiltreesVue vue = new AnomaliesFiltreesVue(new AnomaliesFiltreesVue.Criteres(Optional.of(camp), Optional.empty(),
                Optional.empty(), DEPUIS), List.of(piege), 1, List.of(), Set.of());

        // Act
        String csv = new String(rendu.csv(vue, "fr-CA"), StandardCharsets.UTF_8);

        // Assert
        assertThat(csv.lines()).contains("Site;" + camp);
        assertThat(csv).contains(";\"'=HYPERLINK(\"\"x\"\")\";", ";'+SOMME(A1);").doesNotContain(";=HYPERLINK", ";+SOMME");
    }

    private AnomalieVue incoherence() {
        return new AnomalieVue(new Anomalie(new Anomalie.Constat(TypeAnomalie.SAISIE_INCOHERENTE, GraviteAlerte.CRITIQUE, "r"), camp,
                new Anomalie.Objet(NatureObjetAnomalie.PRODUCTION, "camp|2026-12-04|diner", "Dîner"), JOUR,
                List.of(new Alerte.Facteur("REGLE", "PORTIONS_SANS_PRESENCE"), new Alerte.Facteur("PORTIONS_SERVIES", "20"),
                        new Alerte.Facteur("INCONNU", "x")), Set.of(AnalyseFaussee.RAPPORTS_COUTS, AnalyseFaussee.POPULARITE)),
                "Camp Lac-Vert", EtatAnomalie.EXCLUE);
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
