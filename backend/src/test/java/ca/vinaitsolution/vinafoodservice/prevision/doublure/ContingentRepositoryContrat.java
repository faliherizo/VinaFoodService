package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.CeduleDejaDefinie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.NomContingentDejaUtilise;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des ports d'écriture du module prevision, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ContingentRepositoryContrat {

    ContingentRepository contingents();

    CeduleRepository cedules();

    @Test
    default void doitRelireUnContingentDansSonTenant() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);

        // Act
        Optional<Contingent> relu = contingents().charger(contingent.locataire(), contingent.id());

        // Assert
        assertThat(relu).contains(contingent);
    }

    @Test
    default void doitNeRienRelireDepuisUnAutreTenant() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);

        // Act
        Optional<Contingent> relu = contingents().charger(new LocataireId(UUID.randomUUID()), contingent.id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitListerLesContingentsDuTenantParNom() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Contingent entretien = PrevisionFabrique.contingent(locataire, "Entretien", 40);
        Contingent construction = PrevisionFabrique.contingent(locataire, "Construction", 120);
        contingents().ajouter(entretien);
        contingents().ajouter(construction);
        contingents().ajouter(PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Autre tenant", 10));

        // Act
        List<Contingent> listes = contingents().lister(locataire);

        // Assert
        assertThat(listes).containsExactly(construction, entretien);
    }

    @Test
    default void doitRefuserUnNomDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        contingents().ajouter(PrevisionFabrique.contingent(locataire, "Équipe A", 120));
        Contingent doublon = PrevisionFabrique.contingent(locataire, "Équipe A", 30);

        // Act & Assert
        assertThatExceptionOfType(NomContingentDejaUtilise.class).isThrownBy(() -> contingents().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeNomDansUnAutreTenant() {
        // Arrange
        contingents().ajouter(PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120));
        Contingent ailleurs = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 30);

        // Act
        contingents().ajouter(ailleurs);

        // Assert
        assertThat(contingents().charger(ailleurs.locataire(), ailleurs.id())).contains(ailleurs);
    }

    @Test
    default void doitRelireLesCedulesDUnSiteParPremiereArrivee() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);
        SiteId camp = PrevisionFabrique.site();
        Cedule hiver = PrevisionFabrique.cedule(contingent, camp, "14-7", "2027-01-04");
        Cedule automne = PrevisionFabrique.cedule(contingent, camp, "21-7", "2026-11-02");
        cedules().ajouter(hiver);
        cedules().ajouter(automne);
        cedules().ajouter(PrevisionFabrique.cedule(contingent, PrevisionFabrique.site(), "7-7", "2026-11-02"));

        // Act
        List<Cedule> relues = cedules().duSite(contingent.locataire(), camp);

        // Assert
        assertThat(relues).containsExactly(automne, hiver);
    }

    @Test
    default void doitRelireEnUneFoisLesCedulesDesSitesDemandesDansLeSeulTenant() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);
        SiteId camp = PrevisionFabrique.site();
        SiteId chantier = PrevisionFabrique.site();
        Cedule hiver = PrevisionFabrique.cedule(contingent, camp, "14-7", "2027-01-04");
        Cedule automne = PrevisionFabrique.cedule(contingent, chantier, "21-7", "2026-11-02");
        cedules().ajouter(hiver);
        cedules().ajouter(automne);
        cedules().ajouter(PrevisionFabrique.cedule(contingent, PrevisionFabrique.site(), "7-7", "2026-11-02"));
        Contingent voisin = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe B", 10);
        contingents().ajouter(voisin);
        cedules().ajouter(PrevisionFabrique.cedule(voisin, camp, "7-7", "2026-11-09"));

        // Act
        List<Cedule> relues = cedules().desSites(contingent.locataire(), Set.of(camp, chantier));

        // Assert
        assertThat(relues).containsExactly(automne, hiver);
        assertThat(cedules().desSites(contingent.locataire(), Set.of())).isEmpty();
    }

    @Test
    default void doitRelireLesCedulesDesContingentsDemandes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Contingent demande = PrevisionFabrique.contingent(locataire, "Équipe A", 120);
        Contingent autre = PrevisionFabrique.contingent(locataire, "Équipe B", 60);
        contingents().ajouter(demande);
        contingents().ajouter(autre);
        Cedule retenue = PrevisionFabrique.cedule(demande, PrevisionFabrique.site(), "14-7", "2026-11-02");
        cedules().ajouter(retenue);
        cedules().ajouter(PrevisionFabrique.cedule(autre, PrevisionFabrique.site(), "14-7", "2026-11-02"));

        // Act
        List<Cedule> relues = cedules().desContingents(locataire, List.of(demande.id()));

        // Assert
        assertThat(relues).containsExactly(retenue);
    }

    /** VF-87 : la liste des contingents devient une liste {@code IN} ; au-delà de la borne, refus avant toute requête. */
    @Test
    default void doitRefuserPlusDeDeuxCentsContingents() {
        // Arrange
        List<ContingentId> demandes = IntStream.rangeClosed(0, CeduleRepository.CONTINGENTS_MAX)
                .mapToObj(rang -> new ContingentId(UUID.randomUUID())).toList();
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert (l'adaptateur @Repository traduit l'IllegalArgumentException en InvalidDataAccessApiUsageException)
        assertThatThrownBy(() -> cedules().desContingents(locataire, demandes)).isInstanceOf(RuntimeException.class)
                .hasMessage("Au plus " + CeduleRepository.CONTINGENTS_MAX + " contingents par lecture");
    }

    @Test
    default void doitRelireLesCedulesDeDeuxCentsContingents() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Contingent demande = PrevisionFabrique.contingent(locataire, "Équipe A", 120);
        contingents().ajouter(demande);
        Cedule retenue = PrevisionFabrique.cedule(demande, PrevisionFabrique.site(), "14-7", "2026-11-02");
        cedules().ajouter(retenue);
        List<ContingentId> demandes = Stream.concat(Stream.of(demande.id()), IntStream.range(1, CeduleRepository.CONTINGENTS_MAX)
                .mapToObj(rang -> new ContingentId(UUID.randomUUID()))).toList();

        // Act
        List<Cedule> relues = cedules().desContingents(locataire, demandes);

        // Assert
        assertThat(relues).containsExactly(retenue);
    }

    @Test
    default void doitNeRelireAucuneCeduleDepuisUnAutreTenant() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);
        SiteId camp = PrevisionFabrique.site();
        cedules().ajouter(PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02"));

        // Act
        List<Cedule> relues = cedules().duSite(new LocataireId(UUID.randomUUID()), camp);

        // Assert
        assertThat(relues).isEmpty();
    }

    @Test
    default void doitRefuserUneCeduleDejaDefiniePourCettePremiereArrivee() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);
        SiteId camp = PrevisionFabrique.site();
        cedules().ajouter(PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02"));
        Cedule doublon = PrevisionFabrique.cedule(contingent, camp, "21-7", "2026-11-02");

        // Act & Assert
        assertThatExceptionOfType(CeduleDejaDefinie.class).isThrownBy(() -> cedules().ajouter(doublon));
    }

    @Test
    default void doitCompterLesSeulsContingentsDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        contingents().ajouter(PrevisionFabrique.contingent(locataire, "Équipe A", 120));
        contingents().ajouter(PrevisionFabrique.contingent(locataire, "Équipe B", 40));
        contingents().ajouter(PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 10));

        // Act
        long nombre = contingents().compterContingents(locataire);

        // Assert
        assertThat(nombre).isEqualTo(2);
    }

    @Test
    default void doitCompterLesSeulesCedulesDuTenant() {
        // Arrange
        Contingent contingent = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        Contingent ailleurs = PrevisionFabrique.contingent(new LocataireId(UUID.randomUUID()), "Équipe A", 120);
        contingents().ajouter(contingent);
        contingents().ajouter(ailleurs);
        SiteId camp = PrevisionFabrique.site();
        cedules().ajouter(PrevisionFabrique.cedule(contingent, camp, "14-7", "2026-11-02"));
        cedules().ajouter(PrevisionFabrique.cedule(contingent, camp, "21-7", "2027-01-04"));
        cedules().ajouter(PrevisionFabrique.cedule(ailleurs, camp, "14-7", "2026-11-02"));

        // Act
        long nombre = cedules().compterCedules(contingent.locataire());

        // Assert
        assertThat(nombre).isEqualTo(2);
    }
}
