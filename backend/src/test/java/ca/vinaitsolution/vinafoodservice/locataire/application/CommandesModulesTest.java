package ca.vinaitsolution.vinafoodservice.locataire.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.DefinirModulesLocataireCommande;
import ca.vinaitsolution.vinafoodservice.locataire.application.commande.gestionnaire.DefinirModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesConnus;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireModulesLocataireRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire.LireModulesLocataireGestionnaire;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ModuleLocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.ModulesLocataireMemoire;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffresMemoire;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Désactivation des modules d'un tenant puis lecture de leur état (MT-10 a, CA-1, CA-4). */
class CommandesModulesTest {

    private static final CodeModule SURVEILLANCE = new CodeModule("surveillance");
    private static final CodeModule ALERTE = new CodeModule("alerte");
    private static final CodeModule IDENTITE = new CodeModule("identite");
    private static final ModulesConnus CONNUS = () -> new PolitiqueActivationModules(Set.of(SURVEILLANCE, ALERTE, IDENTITE), Set.of(IDENTITE),
            Map.of(ALERTE, Set.of(SURVEILLANCE)));

    private final ModulesLocataireMemoire memoire = new ModulesLocataireMemoire();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    private List<ModuleLocataireVue> lire(LocataireId tenant) {
        return new LireModulesLocataireGestionnaire(CONNUS, memoire).traiter(new LireModulesLocataireRequete(tenant));
    }

    @Test
    void doitDesactiverLesModulesDesignesEtLesRendreTriesAvecLeurEtat() {
        // Arrange
        memoire.inscrire(locataire);

        // Act
        new DefinirModulesLocataireGestionnaire(CONNUS, memoire, new OffresMemoire(memoire)).traiter(new DefinirModulesLocataireCommande(locataire, List.of(" alerte ")));

        // Assert
        assertThat(lire(locataire)).containsExactly(new ModuleLocataireVue("alerte", false, false, List.of("surveillance")),
                new ModuleLocataireVue("identite", true, true, List.of()), new ModuleLocataireVue("surveillance", false, true, List.of()));
    }

    @Test
    void doitValiderAvantDeChercherLeTenant() {
        // Arrange
        DefinirModulesLocataireCommande commande = new DefinirModulesLocataireCommande(new LocataireId(UUID.randomUUID()), List.of("identite"));
        DefinirModulesLocataireGestionnaire definition = new DefinirModulesLocataireGestionnaire(CONNUS, memoire, new OffresMemoire(memoire));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande));
    }

    @Test
    void doitRefuserUnTenantInconnu() {
        // Arrange
        DefinirModulesLocataireCommande commande = new DefinirModulesLocataireCommande(new LocataireId(UUID.randomUUID()), null);
        DefinirModulesLocataireGestionnaire definition = new DefinirModulesLocataireGestionnaire(CONNUS, memoire, new OffresMemoire(memoire));

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> definition.traiter(commande));
    }

    @Test
    void doitRefuserDeLireLesModulesDUnTenantInconnu() {
        // Arrange
        LocataireId inconnu = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(LocataireIntrouvable.class).isThrownBy(() -> lire(inconnu));
    }
}
