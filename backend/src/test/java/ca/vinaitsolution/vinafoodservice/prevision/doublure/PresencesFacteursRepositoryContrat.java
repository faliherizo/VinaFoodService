package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des ports de présences réelles, de facteurs et de paramètres, exécuté contre la doublure et PostgreSQL (LSP). */
public interface PresencesFacteursRepositoryContrat {

    PresenceReelleRepository presences();

    FacteurRepository facteurs();

    ParametresPrevisionRepository parametres();

    private static PresenceReelle.Repas repas(SiteId site, String jour, TypeRepasId type) {
        return new PresenceReelle.Repas(site, LocalDate.parse(jour), type);
    }

    @Test
    default void doitRelireLaPresenceDUnRepasDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PresenceReelle.Repas diner = repas(PrevisionFabrique.site(), "2026-11-10", new TypeRepasId(UUID.randomUUID()));
        PresenceReelle presence = PrevisionFabrique.presence(locataire, diner, 140);
        presences().enregistrer(presence);

        // Act
        Optional<PresenceReelle> relue = presences().duRepas(locataire, diner);

        // Assert
        assertThat(relue).contains(presence);
    }

    @Test
    default void doitNeRienRelireDUnAutreTenant() {
        // Arrange
        PresenceReelle.Repas diner = repas(PrevisionFabrique.site(), "2026-11-10", new TypeRepasId(UUID.randomUUID()));
        presences().enregistrer(PrevisionFabrique.presence(new LocataireId(UUID.randomUUID()), diner, 140));

        // Act
        Optional<PresenceReelle> relue = presences().duRepas(new LocataireId(UUID.randomUUID()), diner);

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitCorrigerUnePresenceSansEnCreerUneSeconde() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PresenceReelle.Repas diner = repas(PrevisionFabrique.site(), "2026-11-10", new TypeRepasId(UUID.randomUUID()));
        PresenceReelle presence = PrevisionFabrique.presence(locataire, diner, 140);
        presences().enregistrer(presence);
        PresenceReelle corrigee = presence.corrigee(new NombrePresences(152),
                new PresenceReelle.Saisie(PrevisionFabrique.AUTEUR, Instant.parse("2026-11-10T20:00:00Z")));

        // Act
        presences().enregistrer(corrigee);

        // Assert
        assertThat(presences().duSite(locataire, diner.site(), diner.jour(), diner.jour())).containsExactly(corrigee);
    }

    @Test
    default void doitCorrigerLeRepasQuandDeuxPremieresSaisiesSeCroisent() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PresenceReelle.Repas diner = repas(PrevisionFabrique.site(), "2026-11-10", new TypeRepasId(UUID.randomUUID()));
        PresenceReelle tablette = PrevisionFabrique.presence(locataire, diner, 140);
        presences().enregistrer(tablette);
        PresenceReelle poste = PrevisionFabrique.presence(locataire, diner, 152);

        // Act
        presences().enregistrer(poste);

        // Assert
        assertThat(presences().duSite(locataire, diner.site(), diner.jour(), diner.jour())).singleElement()
                .satisfies(presence -> assertThat(presence.id()).isEqualTo(tablette.id()))
                .satisfies(presence -> assertThat(presence.nombre()).isEqualTo(new NombrePresences(152)));
    }

    @Test
    default void doitListerLesPresencesDuSiteSurLaPeriodeParJour() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId camp = PrevisionFabrique.site();
        TypeRepasId souper = new TypeRepasId(UUID.randomUUID());
        PresenceReelle onze = PrevisionFabrique.presence(locataire, repas(camp, "2026-11-11", souper), 150);
        PresenceReelle dix = PrevisionFabrique.presence(locataire, repas(camp, "2026-11-10", souper), 148);
        presences().enregistrer(onze);
        presences().enregistrer(dix);
        presences().enregistrer(PrevisionFabrique.presence(locataire, repas(camp, "2026-11-12", souper), 151));
        presences().enregistrer(PrevisionFabrique.presence(locataire, repas(PrevisionFabrique.site(), "2026-11-10", souper), 20));

        // Act
        List<PresenceReelle> listees = presences().duSite(locataire, camp, LocalDate.parse("2026-11-10"), LocalDate.parse("2026-11-11"));

        // Assert
        assertThat(listees).containsExactly(dix, onze);
    }

    @Test
    default void doitListerEnUneFoisLesPresencesDesSitesDemandesSurLaPeriode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId camp = PrevisionFabrique.site();
        SiteId chantier = PrevisionFabrique.site();
        TypeRepasId souper = new TypeRepasId(UUID.randomUUID());
        PresenceReelle onze = PrevisionFabrique.presence(locataire, repas(camp, "2026-11-11", souper), 150);
        PresenceReelle dix = PrevisionFabrique.presence(locataire, repas(camp, "2026-11-10", souper), 148);
        PresenceReelle auChantier = PrevisionFabrique.presence(locataire, repas(chantier, "2026-11-10", souper), 30);
        presences().enregistrer(onze);
        presences().enregistrer(dix);
        presences().enregistrer(auChantier);
        presences().enregistrer(PrevisionFabrique.presence(locataire, repas(camp, "2026-11-12", souper), 151));
        presences().enregistrer(PrevisionFabrique.presence(locataire, repas(PrevisionFabrique.site(), "2026-11-10", souper), 20));
        presences().enregistrer(PrevisionFabrique.presence(new LocataireId(UUID.randomUUID()), repas(chantier, "2026-11-11", souper), 9));

        // Act
        List<PresenceReelle> listees = presences().desSites(locataire, Set.of(camp, chantier), LocalDate.parse("2026-11-10"),
                LocalDate.parse("2026-11-11"));

        // Assert
        assertThat(listees).containsExactlyInAnyOrder(dix, onze, auChantier);
        assertThat(listees.stream().filter(presence -> presence.repas().site().equals(camp)).toList()).containsExactly(dix, onze);
        assertThat(presences().desSites(locataire, Set.of(), LocalDate.parse("2026-11-10"), LocalDate.parse("2026-11-11"))).isEmpty();
    }

    @Test
    default void doitRelireEtRetirerUnFacteurDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        FacteurPrevision arret = PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-19", -40));
        facteurs().ajouter(arret);
        Optional<FacteurPrevision> relu = facteurs().charger(locataire, arret.id());

        // Act
        facteurs().retirer(locataire, arret.id());

        // Assert
        assertThat(relu).contains(arret);
        assertThat(facteurs().charger(locataire, arret.id())).isEmpty();
    }

    @Test
    default void doitNiRelireNiRetirerLeFacteurDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId autre = new LocataireId(UUID.randomUUID());
        FacteurPrevision arret = PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-19", -40));
        facteurs().ajouter(arret);

        // Act
        facteurs().retirer(autre, arret.id());

        // Assert
        assertThat(facteurs().charger(autre, arret.id())).isEmpty();
        assertThat(facteurs().charger(locataire, arret.id())).contains(arret);
    }

    @Test
    default void doitListerLesFacteursQuiChevauchentLaPeriodeParDebut() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId camp = PrevisionFabrique.site();
        FacteurPrevision visite = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.EVENEMENT,
                new PrevisionFabrique.Periode("2026-11-20", "2026-11-20", 10));
        FacteurPrevision arret = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-01", "2026-11-17", -40));
        facteurs().ajouter(visite);
        facteurs().ajouter(arret);
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-21", "2026-11-30", 5)));
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-17", 5)));

        // Act
        List<FacteurPrevision> listes = facteurs().duSite(locataire, camp, LocalDate.parse("2026-11-17"), LocalDate.parse("2026-11-20"));

        // Assert
        assertThat(listes).containsExactly(arret, visite);
    }

    @Test
    default void doitListerEnUneFoisLesFacteursDesSitesQuiChevauchentLaPeriode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId camp = PrevisionFabrique.site();
        SiteId chantier = PrevisionFabrique.site();
        FacteurPrevision visite = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.EVENEMENT,
                new PrevisionFabrique.Periode("2026-11-20", "2026-11-20", 10));
        FacteurPrevision arret = PrevisionFabrique.facteur(locataire, camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-01", "2026-11-17", -40));
        FacteurPrevision auChantier = PrevisionFabrique.facteur(locataire, chantier, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-18", "2026-11-18", 5));
        facteurs().ajouter(visite);
        facteurs().ajouter(arret);
        facteurs().ajouter(auChantier);
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, chantier, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-21", "2026-11-30", 5)));
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-17", 5)));
        facteurs().ajouter(PrevisionFabrique.facteur(new LocataireId(UUID.randomUUID()), camp, NatureFacteur.TRAVAUX,
                new PrevisionFabrique.Periode("2026-11-17", "2026-11-17", 5)));

        // Act
        List<FacteurPrevision> listes = facteurs().desSites(locataire, Set.of(camp, chantier), LocalDate.parse("2026-11-17"),
                LocalDate.parse("2026-11-20"));

        // Assert
        assertThat(listes).containsExactlyInAnyOrder(arret, visite, auChantier);
        assertThat(listes.stream().filter(facteur -> facteur.site().equals(camp)).toList()).containsExactly(arret, visite);
        assertThat(facteurs().desSites(locataire, Set.of(), LocalDate.parse("2026-11-17"), LocalDate.parse("2026-11-20"))).isEmpty();
    }

    @Test
    default void doitCompterLesSeulsFacteursDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PrevisionFabrique.Periode periode = new PrevisionFabrique.Periode("2026-11-17", "2026-11-19", -40);
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.TRAVAUX, periode));
        facteurs().ajouter(PrevisionFabrique.facteur(locataire, PrevisionFabrique.site(), NatureFacteur.EVENEMENT, periode));
        facteurs().ajouter(PrevisionFabrique.facteur(new LocataireId(UUID.randomUUID()), PrevisionFabrique.site(),
                NatureFacteur.TRAVAUX, periode));

        // Act
        long nombre = facteurs().compter(locataire);

        // Assert
        assertThat(nombre).isEqualTo(2);
    }

    @Test
    default void doitNeRendreAucunParametreAvantLaPremiereEcriture() {
        // Act
        Optional<ParametresPrevision> lus = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitEcrireLesParametresPuisLesRemplacerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresPrevision premiers = remplaces(ParametresPrevision.parDefaut(locataire), CodeStrategie.CONTINGENTS, 0);
        parametres().enregistrer(premiers, VersionAgregat.INITIALE);
        ParametresPrevision seconds = remplaces(parametres().charger(locataire).orElseThrow(), CodeStrategie.CORRECTION_ECARTS, 1);

        // Act
        parametres().enregistrer(seconds, new VersionAgregat(1));

        // Assert
        ParametresPrevision relus = parametres().charger(locataire).orElseThrow();
        assertThat(relus.reglage()).isEqualTo(seconds.reglage());
        assertThat(relus.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(relus.revision().auteur()).contains(PrevisionFabrique.AUTEUR);
    }

    @Test
    default void doitRefuserUneSecondePremiereEcritureEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresPrevision.parDefaut(locataire), CodeStrategie.CONTINGENTS, 0),
                VersionAgregat.INITIALE);
        ParametresPrevision concurrents = remplaces(ParametresPrevision.parDefaut(locataire), CodeStrategie.CORRECTION_ECARTS, 0);

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(concurrents, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(PrevisionFabrique.AUTEUR.sujet()));
        assertThat(parametres().charger(locataire).orElseThrow().reglage().strategie()).isEqualTo(CodeStrategie.CONTINGENTS);
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(remplaces(ParametresPrevision.parDefaut(locataire), CodeStrategie.CONTINGENTS, 0),
                VersionAgregat.INITIALE);
        ParametresPrevision lus = parametres().charger(locataire).orElseThrow();
        parametres().enregistrer(remplaces(lus, CodeStrategie.CORRECTION_ECARTS, 1), new VersionAgregat(1));
        ParametresPrevision perimes = remplaces(parametres().charger(locataire).orElseThrow(), CodeStrategie.CONTINGENTS, 2);

        // Act
        Throwable refus = catchThrowable(() -> parametres().enregistrer(perimes, new VersionAgregat(1)));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(parametres().charger(locataire).orElseThrow().revision().version()).isEqualTo(new VersionAgregat(2));
    }

    private static ParametresPrevision remplaces(ParametresPrevision parametres, CodeStrategie strategie, long versionLue) {
        parametres.remplacer(new ParametresPrevision.Reglage(strategie, new FenetreHistorique(21), new MinimumObservations(3)),
                new Modification(new VersionAgregat(versionLue), PrevisionFabrique.AUTEUR, Instant.parse("2026-11-10T15:00:00Z")));
        return parametres;
    }
}
