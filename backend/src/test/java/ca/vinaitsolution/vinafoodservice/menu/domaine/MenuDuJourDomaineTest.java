package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FenetreMenuDuJour;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Fenêtre du menu du jour du résident (VF-42, ADR 0170) : aujourd'hui par défaut, ± 7 jours, veille et lendemain bornés. */
class MenuDuJourDomaineTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 19);
    private final FenetreMenuDuJour fenetre = new FenetreMenuDuJour(AUJOURDHUI);

    @Test
    void doitLireAujourdhuiParDefaut() {
        // Arrange
        Optional<LocalDate> aucun = Optional.empty();

        // Act
        LocalDate jour = fenetre.jour(aucun);

        // Assert
        assertThat(jour).isEqualTo(AUJOURDHUI);
    }

    @Test
    void doitAdmettreLesBornesDeLaFenetre() {
        // Arrange
        LocalDate premier = AUJOURDHUI.minusDays(7);
        LocalDate dernier = AUJOURDHUI.plusDays(7);

        // Act
        List<LocalDate> admis = Stream.of(premier, dernier).map(jour -> fenetre.jour(Optional.of(jour))).toList();

        // Assert
        assertThat(admis).containsExactly(premier, dernier);
    }

    @Test
    void doitBornerLaVeilleEtLeLendemainALaFenetre() {
        // Arrange
        LocalDate premier = AUJOURDHUI.minusDays(7);
        LocalDate dernier = AUJOURDHUI.plusDays(7);

        // Act
        List<Optional<LocalDate>> voisins = List.of(fenetre.precedent(premier), fenetre.suivant(dernier), fenetre.precedent(AUJOURDHUI),
                fenetre.suivant(AUJOURDHUI));

        // Assert
        assertThat(voisins).containsExactly(Optional.empty(), Optional.empty(), Optional.of(AUJOURDHUI.minusDays(1)),
                Optional.of(AUJOURDHUI.plusDays(1)));
    }

    @Test
    void doitRefuserUnJourHorsDeLaFenetreSurLeChampJour() {
        // Arrange
        Optional<LocalDate> tropTard = Optional.of(AUJOURDHUI.plusDays(8));

        // Act
        Throwable echec = catchThrowable(() -> fenetre.jour(tropTard));

        // Assert
        assertThat(echec).isInstanceOf(ValidationEchouee.class);
        assertThat(((ValidationEchouee) echec).erreurs()).singleElement().satisfies(erreur -> {
            assertThat(erreur.champ()).isEqualTo("jour");
            assertThat(erreur.code()).isEqualTo(FenetreMenuDuJour.HORS_FENETRE);
        });
        assertThat(catchThrowable(() -> fenetre.jour(Optional.of(AUJOURDHUI.minusDays(8))))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDefinirUnePermissionPropreAuMenuDuJour() {
        // Arrange
        PermissionMenu[] permissions = PermissionMenu.values();

        // Act
        String[] codes = Arrays.stream(permissions).map(PermissionMenu::code).toArray(String[]::new);

        // Assert
        assertThat(codes).contains("menu.consulter-jour");
    }
}
