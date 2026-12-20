package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContenuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat du dépôt des profils du tableau de bord (VF-52), exécuté contre la doublure et contre Spring Data JPA (LSP). */
public interface ProfilsCompositionRepositoryContrat {

    Instant LE = Instant.parse("2026-12-20T15:00:00Z").truncatedTo(ChronoUnit.MICROS);
    Acteur AUTEUR = new Acteur("admin-1");

    ProfilsCompositionRepository profils();

    /** Le tenant est inscrit là où la persistance l'exige. */
    LocataireId nouveauLocataire();

    static ProfilComposition profil(LocataireId locataire, String nom, Set<UUID> roles) {
        return new ProfilComposition(locataire, new ProfilCompositionId(UUID.randomUUID()), new ContenuProfil(nom, 1, roles,
                List.of(IndicateurTableau.BUDGET, IndicateurTableau.ALERTES)), Revision.initiale(AUTEUR, LE));
    }

    @Test
    default void doitRelireLeProfilAjouteDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = nouveauLocataire();
        UUID role = UUID.randomUUID();
        ProfilComposition profil = profil(locataire, "Direction", Set.of(role));

        // Act
        profils().ajouter(profil);

        // Assert
        assertThat(profils().charger(locataire, profil.id())).contains(profil);
        assertThat(profils().tous(locataire)).containsExactly(profil);
        assertThat(profils().tous(nouveauLocataire())).isEmpty();
        assertThat(profils().charger(nouveauLocataire(), profil.id())).isEmpty();
    }

    @Test
    default void doitRemplacerSurLaVersionLueEtRefuserUneVersionDepassee() {
        // Arrange
        LocataireId locataire = nouveauLocataire();
        ProfilComposition profil = profil(locataire, "Terrain", Set.of(UUID.randomUUID()));
        profils().ajouter(profil);
        ContenuProfil contenu = new ContenuProfil("Terrain du nord", 2, Set.of(), List.of(IndicateurTableau.PERTES));
        ProfilComposition modifie = profil.modifier(contenu, new Modification(VersionAgregat.INITIALE, AUTEUR, LE.plusSeconds(60)));

        // Act
        profils().remplacer(modifie);

        // Assert
        assertThat(profils().charger(locataire, profil.id())).contains(modifie);
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> profils().remplacer(modifie))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains("admin-1"));
    }

    @Test
    default void doitRefuserUnNomOuUnRoleDejaPris() {
        // Arrange
        LocataireId locataire = nouveauLocataire();
        UUID role = UUID.randomUUID();
        profils().ajouter(profil(locataire, "Direction", Set.of(role)));

        // Act
        List<Throwable> refus = List.of(catchThrowable(() -> profils().ajouter(profil(locataire, "DIRECTION", Set.of()))),
                catchThrowable(() -> profils().ajouter(profil(locataire, "Organisation", Set.of(role)))));

        // Assert
        assertThat(refus).allMatch(ProfilCompositionEnConflit.class::isInstance);
        assertThat(profils().tous(locataire)).hasSize(1);
    }

    @Test
    default void doitRetirerLeProfilEtLibererSesRoles() {
        // Arrange
        LocataireId locataire = nouveauLocataire();
        UUID role = UUID.randomUUID();
        ProfilComposition profil = profil(locataire, "Gestionnaires", Set.of(role));
        profils().ajouter(profil);
        profils().retirer(locataire, profil.id());

        // Act
        profils().ajouter(profil(locataire, "Gestion", Set.of(role)));

        // Assert
        assertThat(profils().charger(locataire, profil.id())).isEqualTo(Optional.empty());
        assertThat(profils().tous(locataire)).singleElement().satisfies(lu -> assertThat(lu.contenu().roles()).containsExactly(role));
    }
}
