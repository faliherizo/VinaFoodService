package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.AppliquerGabaritCommande;
import ca.vinaitsolution.vinafoodservice.referentiel.application.commande.gestionnaire.AppliquerGabaritGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueGabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritAppliqueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurGabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.GabaritIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CataloguesMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** VF-00b, CA-1 et CA-3 sur doublures : un gabarit devient les catalogues d'un tenant neuf, ou rien s'il est inconnu. */
class AppliquerGabaritTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-03T15:00:00Z");
    private static final Acteur OPERATRICE = new Acteur("operatrice-plateforme");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CataloguesMemoire depot = new CataloguesMemoire();
    private final GabaritVue gabarit = new GabaritVue("essai", 1, List.of(
            type("type-repas", "Types de repas", valeur("DEJEUNER", "Déjeuner", "Breakfast"), valeur("SOUPER", "Souper", "Supper")),
            type("saison", "Saisons", valeur("HIVER", "Hiver", "Winter"))));

    @Test
    void doitCreerChaqueCatalogueAvecSesValeursOrdonneesEtEnVigueurDesAujourdhui() {
        // Act
        GabaritAppliqueVue applique = gestionnaire(Optional.of(gabarit)).traiter(new AppliquerGabaritCommande(locataire, "essai",
                OPERATRICE));

        // Assert
        assertThat(applique).isEqualTo(new GabaritAppliqueVue("essai@1", 2));
        assertThat(depot.catalogues(locataire)).extracting(catalogue -> catalogue.code().valeur()).containsExactly("saison", "type-repas");
        Catalogue repas = depot.catalogues(locataire).get(1);
        assertThat(repas.libelles().parLangue()).isEqualTo(Map.of("fr-CA", "Types de repas", "en-CA", "Types de repas (en)"));
        assertThat(repas.revision().auteur()).contains(OPERATRICE);
        assertThat(repas.revision().le()).isEqualTo(MAINTENANT);
        assertThat(depot.valeurs(repas)).satisfiesExactly(
                dejeuner -> verifier(dejeuner, "DEJEUNER", "Breakfast", 10),
                souper -> verifier(souper, "SOUPER", "Supper", 20));
    }

    @Test
    void doitRefuserUnGabaritInconnuSansRienCreer() {
        // Arrange
        AppliquerGabaritCommande commande = new AppliquerGabaritCommande(locataire, "inconnu", OPERATRICE);

        // Act
        Throwable refus = catchThrowable(() -> gestionnaire(Optional.empty()).traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(GabaritIntrouvable.class).extracting(erreur -> ((GabaritIntrouvable) erreur).code())
                .isEqualTo("referentiel.gabarit-introuvable");
        assertThat(depot.catalogues(locataire)).isEmpty();
    }

    @Test
    void doitRefuserUneValeurDuGabaritQuiEnfreintLesReglesDuReferentiel() {
        // Arrange
        GabaritVue fautif = new GabaritVue("fautif", 1, List.of(type("saison", "Saisons", valeur("hiver", "Hiver", "Winter"))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> gestionnaire(Optional.of(fautif))
                .traiter(new AppliquerGabaritCommande(locataire, "fautif", OPERATRICE)));
    }

    private AppliquerGabaritGestionnaire gestionnaire(Optional<GabaritVue> trouve) {
        return new AppliquerGabaritGestionnaire(code -> trouve, new AppliquerGabaritGestionnaire.Depots(depot, depot), UUID::randomUUID,
                new HorlogeReglable(MAINTENANT));
    }

    private static void verifier(ValeurCatalogue valeur, String code, String anglais, int ordre) {
        assertThat(valeur.identite().code().valeur()).isEqualTo(code);
        assertThat(valeur.presentation().libelles().parLangue()).containsEntry("en-CA", anglais);
        assertThat(valeur.presentation().ordre().valeur()).isEqualTo(ordre);
        assertThat(valeur.periode().effetDu()).isEqualTo(LocalDate.parse("2026-12-03"));
        assertThat(valeur.periode().estClose()).isFalse();
    }

    private static CatalogueGabaritVue type(String code, String libelle, ValeurGabaritVue... valeurs) {
        return new CatalogueGabaritVue(code, Map.of("fr-CA", libelle, "en-CA", libelle + " (en)"), List.of(valeurs));
    }

    private static ValeurGabaritVue valeur(String code, String francais, String anglais) {
        return new ValeurGabaritVue(code, Map.of("fr-CA", francais, "en-CA", anglais));
    }
}
