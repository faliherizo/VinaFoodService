package ca.vinaitsolution.vinafoodservice.configuration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.politique.PolitiqueChoixProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContenuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Profils du tableau de bord (VF-52, ADR 0180) : contenu valide, version, rattachement aux rôles, choix déterministe. */
class ProfilsCompositionDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur AUTEUR = new Acteur("admin-1");
    private static final Instant LE = Instant.parse("2026-12-20T15:00:00Z");
    private static final List<IndicateurTableau> INDICATEURS = List.of(IndicateurTableau.BUDGET);

    private static ProfilComposition profil(String nom, int priorite, Set<UUID> roles, UUID id) {
        return new ProfilComposition(LOCATAIRE, new ProfilCompositionId(id), new ContenuProfil(nom, priorite, roles, INDICATEURS),
                Revision.initiale(AUTEUR, LE));
    }

    @Test
    void doitGarderLeContenuValideEtCopierSesListes() {
        // Arrange
        UUID role = UUID.randomUUID();

        // Act
        ContenuProfil contenu = new ContenuProfil("D".repeat(ContenuProfil.NOM_MAX), ContenuProfil.PRIORITE_MAX, Set.of(role), INDICATEURS);

        // Assert
        assertThat(contenu.roles()).containsExactly(role);
        assertThat(contenu.indicateurs()).containsExactly(IndicateurTableau.BUDGET);
        assertThat(ContenuProfil.estPrioriteValide(1)).isTrue();
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("contenusInvalides")
    void doitRefuserUnContenuInvalide(String nom, int priorite, int roles, List<IndicateurTableau> indicateurs) {
        // Arrange
        Set<UUID> rattaches = IntStream.range(0, roles).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ContenuProfil(nom, priorite, rattaches, indicateurs));
    }

    static Stream<Arguments> contenusInvalides() {
        return Stream.of(Arguments.of("", 1, 0, INDICATEURS),
                Arguments.of(" Direction ", 1, 0, INDICATEURS),
                Arguments.of("D".repeat(ContenuProfil.NOM_MAX + 1), 1, 0, INDICATEURS),
                Arguments.of("Direction", 0, 0, INDICATEURS),
                Arguments.of("Direction", ContenuProfil.PRIORITE_MAX + 1, 0, INDICATEURS),
                Arguments.of("Direction", 1, ContenuProfil.ROLES_MAX + 1, INDICATEURS),
                Arguments.of("Direction", 1, 0, List.of()));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("incomplets")
    void doitRefuserUnContenuOuUnProfilIncomplet(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> incomplets() {
        ContenuProfil contenu = new ContenuProfil("A", 1, Set.of(), INDICATEURS);
        ProfilCompositionId id = new ProfilCompositionId(UUID.randomUUID());
        Revision revision = Revision.initiale(AUTEUR, LE);
        return Stream.of(() -> new ContenuProfil(null, 1, Set.of(), INDICATEURS), () -> new ProfilCompositionId(null),
                () -> new ProfilComposition(null, id, contenu, revision), () -> new ProfilComposition(LOCATAIRE, null, contenu, revision),
                () -> new ProfilComposition(LOCATAIRE, id, null, revision), () -> new ProfilComposition(LOCATAIRE, id, contenu, null));
    }

    @Test
    void doitPasserALaVersionSuivanteSurLaVersionLue() {
        // Arrange
        ProfilComposition profil = profil("Terrain", 1, Set.of(), UUID.randomUUID());
        ContenuProfil nouveau = new ContenuProfil("Terrain du nord", 2, Set.of(), List.of(IndicateurTableau.ALERTES));

        // Act
        ProfilComposition modifie = profil.modifier(nouveau, new Modification(VersionAgregat.INITIALE, new Acteur("admin-2"), LE.plusSeconds(1)));

        // Assert
        assertThat(modifie.contenu()).isEqualTo(nouveau);
        assertThat(modifie.id()).isEqualTo(profil.id());
        assertThat(modifie.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(modifie.revision().auteur()).contains(new Acteur("admin-2"));
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        ProfilComposition profil = profil("Terrain", 1, Set.of(), UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> profil.modifier(profil.contenu(),
                new Modification(new VersionAgregat(3), AUTEUR, LE))).satisfies(refus -> assertThat(refus.sujetAuteur()).contains("admin-1"));
    }

    @Test
    void doitConcernerUnePersonneQuiPorteUnDeSesRoles() {
        // Arrange
        UUID chef = UUID.randomUUID();
        ProfilComposition terrain = profil("Terrain", 1, Set.of(chef, UUID.randomUUID()), UUID.randomUUID());

        // Act
        List<Boolean> concernes = Stream.of(Set.of(chef), Set.of(UUID.randomUUID()), Set.<UUID>of()).map(terrain::concerne).toList();

        // Assert
        assertThat(concernes).containsExactly(true, false, false);
    }

    @Test
    void doitChoisirLaPlusFortePrioriteParmiLesProfilsDeSesRoles() {
        // Arrange
        UUID chef = UUID.randomUUID();
        UUID direction = UUID.randomUUID();
        ProfilComposition terrain = profil("Terrain", 5, Set.of(chef), UUID.randomUUID());
        ProfilComposition directionProfil = profil("Direction", 2, Set.of(direction), UUID.randomUUID());
        ProfilComposition etranger = profil("Organisation", 1, Set.of(UUID.randomUUID()), UUID.randomUUID());

        // Act
        List<Optional<ProfilComposition>> choix = List.of(
                PolitiqueChoixProfil.choisir(List.of(terrain, directionProfil, etranger), Set.of(chef, direction)),
                PolitiqueChoixProfil.choisir(List.of(terrain, etranger), Set.of(chef)),
                PolitiqueChoixProfil.choisir(List.of(terrain, etranger), Set.of(UUID.randomUUID())));

        // Assert
        assertThat(choix).containsExactly(Optional.of(directionProfil), Optional.of(terrain), Optional.empty());
    }

    @Test
    void doitDepartagerAPrioriteEgaleParNomPuisParIdentifiant() {
        // Arrange
        UUID role = UUID.randomUUID();
        UUID autre = UUID.randomUUID();
        ProfilComposition beta = profil("beta", 1, Set.of(role), UUID.fromString("00000000-0000-4000-8000-000000000001"));
        ProfilComposition alpha = profil("Alpha", 1, Set.of(autre), UUID.fromString("00000000-0000-4000-8000-000000000009"));
        ProfilComposition alphaBis = profil("alpha", 1, Set.of(UUID.randomUUID()), UUID.fromString("00000000-0000-4000-8000-000000000002"));

        // Act
        List<ProfilComposition> ordonnes = PolitiqueChoixProfil.ordonner(List.of(beta, alpha, alphaBis));

        // Assert
        assertThat(ordonnes).containsExactly(alphaBis, alpha, beta);
        assertThat(PolitiqueChoixProfil.choisir(List.of(beta, alpha), Set.of(role, autre))).contains(alpha);
    }

    @Test
    void doitLaisserLeBudgetHorsDeLaCompositionParDefaut() {
        // Act
        TableauDeBord parDefaut = TableauDeBord.parDefaut(LOCATAIRE);

        // Assert
        assertThat(parDefaut.indicateurs()).hasSize(IndicateurTableau.values().length - 1).doesNotContain(IndicateurTableau.BUDGET)
                .isEqualTo(IndicateurTableau.parDefaut());
        assertThat(IndicateurTableau.BUDGET.permission()).isEqualTo("finance.budget.lire");
    }

    @Test
    void doitNommerSesRefusParDesCodesStables() {
        // Act
        List<String> codes = List.of(new ProfilCompositionIntrouvable().code(), new ProfilCompositionEnConflit().code());

        // Assert
        assertThat(codes).containsExactly("configuration.tableau.profil-introuvable", "configuration.tableau.profil-en-conflit");
    }
}
