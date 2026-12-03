package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port publié des personnes habilitées (VM-09), exécuté contre la doublure et contre l'adaptateur SQL (LSP) : comptes
 * actifs du tenant détenant la permission, par nom affiché, paginés ; un compte inactif, sans la permission ou d'un autre tenant
 * n'est jamais rendu.
 */
public interface PersonnesHabiliteesContrat {

    String PERMISSION = "suivi.listes-travail.gerer";

    PersonnesHabilitees port();

    /** Inscrit un compte du tenant, actif ou non, auquel un rôle accorde ces permissions ; rend son identifiant. */
    UUID inscrire(LocataireId locataire, String nom, boolean estActif, Set<String> permissions);

    @Test
    default void doitRendreParNomLesComptesActifsQuiDetiennentLaPermission() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID beatrice = inscrire(locataire, "Béatrice Test", true, Set.of(PERMISSION, "audit.lire"));
        UUID alain = inscrire(locataire, "Alain Test", true, Set.of(PERMISSION));
        inscrire(locataire, "Inactive Test", false, Set.of(PERMISSION));
        inscrire(locataire, "Autre Test", true, Set.of("audit.lire"));
        inscrire(new LocataireId(UUID.randomUUID()), "Ailleurs Test", true, Set.of(PERMISSION));

        // Act
        Page<PersonneHabiliteeVue> page = port().detenant(locataire, PERMISSION, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(PersonneHabiliteeVue::id).containsExactly(alain);
        assertThat(port().detenant(locataire, PERMISSION, new Pagination(2, 1)).elements()).extracting(PersonneHabiliteeVue::id)
                .containsExactly(beatrice);
        assertThat(page.elements().getFirst().nomAffiche()).isEqualTo("Alain Test");
        assertThat(page.elements().getFirst().sujet()).isNotBlank();
    }

    @Test
    default void doitTrouverUnComptePourSonIdentifiantSeulementSIlEstHabilite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID habilite = inscrire(locataire, "Habilitée Test", true, Set.of(PERMISSION));
        UUID inactif = inscrire(locataire, "Inactif Test", false, Set.of(PERMISSION));

        // Act
        var trouve = port().parId(locataire, habilite.toString(), PERMISSION);

        // Assert
        assertThat(trouve).map(PersonneHabiliteeVue::id).contains(habilite);
        assertThat(port().parId(locataire, inactif.toString(), PERMISSION)).isEmpty();
        assertThat(port().parId(locataire, habilite.toString(), "audit.lire")).isEmpty();
        assertThat(port().parId(new LocataireId(UUID.randomUUID()), habilite.toString(), PERMISSION)).isEmpty();
        assertThat(port().parId(locataire, "pas-un-uuid", PERMISSION)).isEmpty();
        assertThat(port().parId(locataire, null, PERMISSION)).isEmpty();
    }
}
