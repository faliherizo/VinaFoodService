package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Contrat du profil OData (VF-47), exécuté contre la doublure et contre PostgreSQL (LSP) : absent tant qu'il n'est pas enregistré,
 * relu à l'identique, remplacé sur la version lue seulement, propre au tenant.
 */
public interface ProfilODataRepositoryContrat {

    ProfilODataRepository profilsOData();

    /** Profil renommé : collection des budgets, centre de coûts, filtre incrémental et envoi du secret dans le corps. */
    static ProfilOData.Contenu renomme() {
        Map<CollectionOData, NomOData> collections = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.collections());
        collections.put(CollectionOData.BUDGETS, new NomOData("ZBudgetsCds"));
        Map<ChampOData, NomOData> champs = new EnumMap<>(ProfilOData.Contenu.PAR_DEFAUT.champs());
        champs.put(ChampOData.CENTRE_COUTS, new NomOData("KOSTL"));
        return new ProfilOData.Contenu(collections, champs, new NomOData("ChangedOn"), EnvoiSecret.CORPS);
    }

    private ProfilOData premier(LocataireId locataire) {
        ProfilOData profil = ProfilOData.parDefaut(locataire).remplacer(renomme(), EchangesFabrique.modification(0));
        profilsOData().enregistrer(profil, VersionAgregat.INITIALE);
        return profil;
    }

    @Test
    default void doitEtreAbsentTantQuIlNEstPasEnregistre() {
        // Act
        Optional<ProfilOData> lu = profilsOData().charger(EchangesFabrique.locataire());

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitRelireLeProfilALIdentique() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ProfilOData profil = premier(locataire);

        // Act
        Optional<ProfilOData> lu = profilsOData().charger(locataire);

        // Assert
        assertThat(lu).contains(profil);
    }

    @Test
    default void doitRemplacerSurLaVersionLue() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ProfilOData remplace = premier(locataire).remplacer(ProfilOData.Contenu.PAR_DEFAUT, EchangesFabrique.modification(1));

        // Act
        profilsOData().enregistrer(remplace, new VersionAgregat(1));

        // Assert
        assertThat(profilsOData().charger(locataire)).get().satisfies(lu -> {
            assertThat(lu.contenu()).isEqualTo(ProfilOData.Contenu.PAR_DEFAUT);
            assertThat(lu.revision().version().numero()).isEqualTo(2);
        });
    }

    @Test
    default void doitRefuserUneVersionDepassee() {
        // Arrange
        LocataireId locataire = EchangesFabrique.locataire();
        ProfilOData profil = premier(locataire);
        ProfilOData concurrent = ProfilOData.parDefaut(locataire).remplacer(ProfilOData.Contenu.PAR_DEFAUT, EchangesFabrique.modification(0));

        // Act
        Throwable refus = catchThrowable(() -> profilsOData().enregistrer(concurrent, VersionAgregat.INITIALE));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(profilsOData().charger(locataire)).contains(profil);
    }

    @Test
    default void doitRefuserUnRemplacementSansProfilEnregistre() {
        // Arrange
        ProfilOData profil = ProfilOData.parDefaut(EchangesFabrique.locataire()).remplacer(renomme(), EchangesFabrique.modification(0));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> profilsOData().enregistrer(profil,
                new VersionAgregat(3)));
    }

    @Test
    default void doitCantonnerLeProfilASonTenant() {
        // Arrange
        premier(EchangesFabrique.locataire());

        // Act
        Optional<ProfilOData> autre = profilsOData().charger(EchangesFabrique.locataire());

        // Assert
        assertThat(autre).isEmpty();
    }
}
