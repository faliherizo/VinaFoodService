package ca.vinaitsolution.vinafoodservice.audit.application;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.TracerSaisieCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.TracerSaisieGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.ListerSaisiesRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.ListerSaisiesGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.service.AuteursSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.TraceSaisieVue;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesContrat;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Journal des saisies (VF-31, EF-62) : ajout seul, consultation limitée aux sites de la portée, auteur nommé pour qui peut
 * l'identifier sur tout le tenant, réduit à ses rôles sinon.
 */
class SaisiesApplicationTest {

    private static final String LIRE = "audit.saisies.lire";
    private static final String IDENTIFIER = "audit.saisies.identifier";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID camp = UUID.randomUUID();
    private final UUID cafeteria = UUID.randomUUID();
    private final TracesSaisiesMemoire memoire = new TracesSaisiesMemoire();
    private final Map<String, Optional<Set<UUID>>> permissions = new HashMap<>();
    private final PorteeUtilisateur portee = permission -> permissions.getOrDefault(permission, Optional.of(Set.of()));
    private final AuteursSaisies auteurs = new AuteursSaisies((tenant, auteur) -> Optional.of("Nom de " + auteur.sujet()),
            (tenant, acteurs) -> Map.of(new Acteur("chef"), List.of("Chef de cuisine")));
    private final ListerSaisiesGestionnaire liste = new ListerSaisiesGestionnaire(memoire, portee, auteurs);

    @BeforeEach
    void tracer() {
        TracerSaisieGestionnaire tracer = new TracerSaisieGestionnaire(memoire);
        tracer.traiter(new TracerSaisieCommande(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle", Optional.of(camp),
                "a", TracesSaisiesContrat.LE)));
        tracer.traiter(new TracerSaisieCommande(locataire, TracesSaisiesContrat.trace("prevision.presence-reelle",
                Optional.of(cafeteria), "b", TracesSaisiesContrat.LE)));
    }

    private ListerSaisiesRequete requete(Optional<LocalDate> debut, Optional<LocalDate> fin) {
        return new ListerSaisiesRequete(locataire, new CriteresSaisies(Optional.empty(), Optional.empty(), Optional.empty(), debut, fin,
                Optional.empty()), new Pagination(1, 20));
    }

    @Test
    void doitReduireLAuteurASesRolesEtLimiterALaPortee() {
        // Arrange
        permissions.put(LIRE, Optional.of(Set.of(camp)));

        // Act
        Page<TraceSaisieVue> page = liste.traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.trace().repere().objet()).isEqualTo("a");
            assertThat(vue.nomAuteur()).isEmpty();
            assertThat(vue.rolesAuteur()).containsExactly("Chef de cuisine");
        });
    }

    @Test
    void doitNommerLAuteurPourQuiPeutLIdentifierSurToutLeTenant() {
        // Arrange
        permissions.put(LIRE, Optional.empty());
        permissions.put(IDENTIFIER, Optional.empty());

        // Act
        Page<TraceSaisieVue> page = liste.traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(page.elements()).hasSize(2).allSatisfy(vue -> {
            assertThat(vue.nomAuteur()).contains("Nom de chef");
            assertThat(vue.rolesAuteur()).isEmpty();
        });
    }

    @Test
    void doitTairLeNomSiLIdentificationNeVautQuePourDesSites() {
        // Arrange
        permissions.put(LIRE, Optional.empty());
        permissions.put(IDENTIFIER, Optional.of(Set.of(camp)));

        // Act
        Page<TraceSaisieVue> page = liste.traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(page.elements()).hasSize(2).allSatisfy(vue -> assertThat(vue.nomAuteur()).isEmpty());
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Arrange
        permissions.put(LIRE, Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> liste.traiter(requete(Optional.of(LocalDate.of(2026, 12, 5)), Optional.of(LocalDate.of(2026, 12, 1)))))
                .isInstanceOf(ValidationEchouee.class);
    }
}
