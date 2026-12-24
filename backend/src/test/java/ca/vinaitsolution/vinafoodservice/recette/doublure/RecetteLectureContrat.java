package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat du port de lecture des recettes, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface RecetteLectureContrat {

    RecetteRepository recettes();

    RecetteLecture lecture();

    private Recette brouillon(LocataireId locataire, String nom) {
        Recette recette = RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), nom);
        recettes().ajouter(recette);
        return recette;
    }

    /** Recette dont la version 1 est active (poulet, lait, farine) ; avec un brouillon 2 vide si demandé. */
    private Recette active(LocataireId locataire, String nom, boolean avecBrouillon) {
        Recette recette = brouillon(locataire, nom);
        Recette active = recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1));
        Recette finale = avecBrouillon ? active.ouvrirVersion(RecetteFabrique.modification(2))
                .modifierBrouillon(RecetteFabrique.sansLait(), RecetteFabrique.modification(3)) : active;
        recettes().mettreAJour(finale, VersionAgregat.INITIALE);
        return finale;
    }

    private static CriteresRecettes criteres(Optional<String> recherche, Optional<EtatRecette> etat, Optional<Set<UUID>> exclues) {
        return new CriteresRecettes(recherche, Optional.empty(), etat, exclues);
    }

    @Test
    default void doitListerParNomNormaliseAvecLaVersionAffichee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette poulet = active(locataire, "Poulet à la crème", false);
        brouillon(locataire, "crêpes");
        brouillon(new LocataireId(UUID.randomUUID()), "Autre tenant");

        // Act
        Page<RecetteResumeVue> page = lecture().recettes(locataire, CriteresRecettes.AUCUN, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(vue -> vue.identification().nom()).containsExactly("crêpes", "Poulet à la crème");
        RecetteResumeVue resume = page.elements().get(1);
        assertThat(resume.identification().id()).isEqualTo(poulet.id().valeur());
        assertThat(resume.identification().typePlatId()).isEqualTo(RecetteFabrique.CASSEROLE.valeur());
        assertThat(resume.versions().active()).contains(1);
        assertThat(resume.versions().brouillon()).isEmpty();
        assertThat(resume.portionsBase()).isEqualTo(10);
        assertThat(resume.estGabarit()).isFalse();
        assertThat(resume.denrees()).containsExactly(RecetteFabrique.POULET.valeur(), RecetteFabrique.LAIT.valeur(),
                RecetteFabrique.FARINE.valeur());
        assertThat(resume.allergenes()).isEmpty();
    }

    @Test
    default void doitSignalerAuBottinUnGabaritParSaVersionAffichee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = brouillon(locataire, "Sauté de protéines");
        recettes().mettreAJour(recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0))
                .activerBrouillon(RecetteFabrique.modification(1)), VersionAgregat.INITIALE);

        // Act
        Page<RecetteResumeVue> page = lecture().recettes(locataire, CriteresRecettes.AUCUN, new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(RecetteResumeVue::estGabarit).containsExactly(true);
    }

    @Test
    default void doitPaginerEtFiltrerParTexteTypeEtEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        active(locataire, "Poulet crème", false);
        active(locataire, "Poulet au beurre", true);
        brouillon(locataire, "Pouding_chômeur");

        // Act
        Page<RecetteResumeVue> seconde = lecture().recettes(locataire, CriteresRecettes.AUCUN, new Pagination(2, 2));

        // Assert
        assertThat(seconde.elements()).extracting(vue -> vue.identification().nom()).containsExactly("Poulet crème");
        assertThat(seconde.total()).isEqualTo(3);
        assertThat(noms(locataire, criteres(Optional.of("  POULET  "), Optional.empty(), Optional.empty())))
                .containsExactly("Poulet au beurre", "Poulet crème");
        assertThat(noms(locataire, criteres(Optional.of("poudin_"), Optional.empty(), Optional.empty()))).isEmpty();
        assertThat(noms(locataire, criteres(Optional.of("g_c"), Optional.empty(), Optional.empty()))).containsExactly("Pouding_chômeur");
        assertThat(noms(locataire, criteres(Optional.empty(), Optional.of(EtatRecette.ACTIVE), Optional.empty())))
                .containsExactly("Poulet crème");
        assertThat(noms(locataire, criteres(Optional.empty(), Optional.of(EtatRecette.PROPOSEE), Optional.empty())))
                .containsExactly("Poulet au beurre");
        assertThat(noms(locataire, criteres(Optional.empty(), Optional.of(EtatRecette.BROUILLON), Optional.empty())))
                .containsExactly("Pouding_chômeur");
        assertThat(noms(locataire, new CriteresRecettes(Optional.empty(), Optional.of(RecetteFabrique.VEGETARIEN.valeur()),
                Optional.empty(), Optional.empty()))).isEmpty();
    }

    @Test
    default void doitEcarterLesRecettesDontLaVersionAfficheeEmploieUneDenreeExclue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        active(locataire, "Poulet à la crème", true);
        brouillon(locataire, "Crêpes");

        // Act
        List<String> sansLait = noms(locataire, criteres(Optional.empty(), Optional.empty(),
                Optional.of(Set.of(RecetteFabrique.LAIT.valeur()))));

        // Assert
        assertThat(sansLait).containsExactly("Crêpes");
        assertThat(noms(locataire, criteres(Optional.empty(), Optional.empty(), Optional.of(Set.of()))))
                .containsExactly("Crêpes", "Poulet à la crème");
    }

    @Test
    default void doitLireLaFicheEtSonHistorique() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = active(locataire, "Poulet à la crème", true);

        // Act
        Optional<RecetteVue> vue = lecture().recette(locataire, recette.id());

        // Assert
        assertThat(vue).get().satisfies(fiche -> {
            assertThat(fiche.identification().nom()).isEqualTo("Poulet à la crème");
            assertThat(fiche.numeros().etat()).isEqualTo(EtatRecette.PROPOSEE);
            assertThat(fiche.version()).isEqualTo(4);
            assertThat(fiche.versions()).extracting(VersionResumeVue::numero, VersionResumeVue::etat)
                    .containsExactly(tuple(1, EtatVersion.ACTIVE),
                            tuple(2, EtatVersion.BROUILLON));
        });
        assertThat(lecture().recette(new LocataireId(UUID.randomUUID()), recette.id())).isEmpty();
    }

    @Test
    default void doitLireLeContenuDUneVersion() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Recette recette = active(locataire, "Poulet à la crème", false);

        // Act
        Optional<VersionLueVue> version = lecture().version(locataire, recette.id(), 1);

        // Assert
        assertThat(version).get().satisfies(lue -> {
            assertThat(lue.contenu()).isEqualTo(RecetteFabrique.complet());
            assertThat(lue.resume().etat()).isEqualTo(EtatVersion.ACTIVE);
            assertThat(lue.resume().jalons().activeeLe()).contains(RecetteFabrique.modification(1).le());
        });
        assertThat(lecture().version(locataire, recette.id(), 2)).isEmpty();
        assertThat(lecture().version(new LocataireId(UUID.randomUUID()), recette.id(), 1)).isEmpty();
    }

    private List<String> noms(LocataireId locataire, CriteresRecettes criteres) {
        return lecture().recettes(locataire, criteres, new Pagination(1, 20)).elements().stream()
                .map(vue -> vue.identification().nom()).toList();
    }
}
