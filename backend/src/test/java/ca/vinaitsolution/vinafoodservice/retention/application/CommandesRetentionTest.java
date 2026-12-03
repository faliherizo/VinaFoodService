package ca.vinaitsolution.vinafoodservice.retention.application;

import ca.vinaitsolution.vinafoodservice.retention.doublure.ArchivageMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.DefinirDureesCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.DefinirDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire.PurgerGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.LireDureesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.ListerPurgesRequete;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.LireDureesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.requete.gestionnaire.ListerPurgesGestionnaire;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.CategorieVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DureesVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.PurgeVue;
import ca.vinaitsolution.vinafoodservice.retention.doublure.DureesRetentionMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RegistrePurgesMemoire;
import ca.vinaitsolution.vinafoodservice.retention.doublure.RetentionFabrique;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Politique (CA-4) et purge (CA-1 à CA-3) sur doublures : seules les catégories dotées d'une durée sont purgées et consignées. */
class CommandesRetentionTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DureesRetentionMemoire politiques = new DureesRetentionMemoire();
    private final RegistrePurgesMemoire registre = new RegistrePurgesMemoire();
    private final List<String> demandes = new ArrayList<>();

    /** Destruction simulée : 7 lignes de traces, rien ailleurs ; retient chaque demande. */
    private final Destruction destruction = (tenant, categorie, avant, limite) -> {
        demandes.add(categorie + "<" + avant + "#" + limite);
        return "TRACES_MESSAGES".equals(categorie) ? 7 : 0;
    };

    @Test
    void doitPurgerEtConsignerSeulementLesCategoriesDotees() {
        // Arrange
        definir(Map.of("TRACES_MESSAGES", 30, "NOTIFICATIONS", 90));

        // Act
        int detruites = purge().traiter(new PurgerCommande(locataire));

        // Assert
        assertThat(detruites).isEqualTo(7);
        assertThat(demandes).containsExactly("TRACES_MESSAGES<2026-10-13T03:00:00Z#1000",
                "QUARANTAINE_MESSAGES<2025-11-12T03:00:00Z#1000", "NOTIFICATIONS<2026-08-14T03:00:00Z#1000",
                "JOURNAL_ACCES<2024-11-12T03:00:00Z#1000");
        assertThat(lister()).singleElement().satisfies(vue -> {
            assertThat(vue.cible()).isEqualTo(new PurgeVue.Cible("TRACES_MESSAGES", "ADMINISTRATIVE", "DESTRUCTION"));
            assertThat(vue.detruites()).isEqualTo(7);
            assertThat(vue.avant()).isEqualTo(Instant.parse("2026-10-13T03:00:00Z"));
        });
    }

    @Test
    void doitNeDetruireSansPolitiqueQueLaQuarantaineDepuisUnAnEtLeJournalDesAccesDepuisDeuxAns() {
        // Act
        int detruites = purge().traiter(new PurgerCommande(locataire));

        // Assert
        assertThat(detruites).isZero();
        assertThat(demandes).containsExactly("QUARANTAINE_MESSAGES<2025-11-12T03:00:00Z#1000", "JOURNAL_ACCES<2024-11-12T03:00:00Z#1000");
        assertThat(lister()).isEmpty();
    }

    @Test
    void doitRendreLesDureesEtLesBornesDesCategories() {
        // Arrange
        definir(Map.of("CONSULTATIONS_SENSIBLES", 730));

        // Act
        Optional<DureesVue> vue = new LireDureesGestionnaire(politiques).traiter(new LireDureesRequete(locataire));

        // Assert
        assertThat(vue).get().satisfies(politique -> {
            assertThat(politique.durees()).isEqualTo(Map.of("CONSULTATIONS_SENSIBLES", 730));
            assertThat(politique.categories()).containsExactly(
                    new CategorieVue("TRACES_MESSAGES", "ADMINISTRATIVE", false, new CategorieVue.Bornes(30, 3650)),
                    new CategorieVue("QUARANTAINE_MESSAGES", "ADMINISTRATIVE", false, new CategorieVue.Bornes(30, 3650)),
                    new CategorieVue("NOTIFICATIONS", "ADMINISTRATIVE", false, new CategorieVue.Bornes(30, 3650)),
                    new CategorieVue("CONSULTATIONS_SENSIBLES", "AUDIT", false, new CategorieVue.Bornes(365, 3650)),
                    new CategorieVue("JOURNAL_ACCES", "AUDIT", false, new CategorieVue.Bornes(365, 3650)),
                    new CategorieVue("SEJOURS_CLOS", "CLINIQUE", true, new CategorieVue.Bornes(365, 36_500)),
                    new CategorieVue("INTERVENTIONS", "CLINIQUE", true, new CategorieVue.Bornes(365, 36_500)));
            assertThat(politique.archivage()).isEqualTo(new CategorieVue.Bornes(30, 36_500));
        });
    }

    @Test
    void doitRefuserParChampUneCategorieInconnueEtDesDureesHorsBornesOuAbsentes() {
        // Arrange
        Map<String, Integer> durees = new HashMap<>(Map.of("PATIENTS", 365, "CONSULTATIONS_SENSIBLES", 10));
        durees.put("NOTIFICATIONS", null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(durees)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("durees.CONSULTATIONS_SENSIBLES", "retention.duree-hors-bornes"),
                        new ErreurChamp("durees.NOTIFICATIONS", "retention.duree-hors-bornes"),
                        new ErreurChamp("durees.PATIENTS", "retention.categorie-inconnue")));
    }

    private void definir(Map<String, Integer> durees) {
        new DefinirDureesGestionnaire(politiques).traiter(new DefinirDureesCommande(locataire, durees, Map.of(), new Acteur("admin-1")));
    }

    private PurgerGestionnaire purge() {
        return new PurgerGestionnaire(politiques, new PurgerGestionnaire.Operations(destruction, new ArchivageMemoire()), registre,
                new PurgerGestionnaire.Services(RetentionFabrique.horloge(), UUID::randomUUID));
    }

    private List<PurgeVue> lister() {
        return new ListerPurgesGestionnaire(registre).traiter(new ListerPurgesRequete(locataire, new Pagination(1, 20))).elements();
    }
}
