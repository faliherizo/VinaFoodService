package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OffreVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.TarifVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.CodeOffreDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du catalogue des offres et de l'abonnement, exécuté contre la doublure et contre PostgreSQL (LSP, ADR 0020). */
public interface OffreRepositoryContrat {

    OffreRepository offres();

    OffreLecture lecture();

    ModulesLocataireRepository modules();

    /** Tenant inscrit au registre, sans offre. */
    LocataireId tenantInscrit();

    @Test
    default void doitRelireUneOffreAjoutee() {
        // Arrange
        Offre offre = OffreFabrique.offre(LocataireFabrique.codeUnique(), Optional.of(12));

        // Act
        offres().ajouter(offre);

        // Assert
        assertThat(offres().charger(offre.id())).get().usingRecursiveComparison().isEqualTo(offre);
    }

    @Test
    default void doitRefuserUnCodeDOffreDejaUtilise() {
        // Arrange
        String code = LocataireFabrique.codeUnique();
        offres().ajouter(OffreFabrique.offre(code, Optional.empty()));
        Offre doublon = OffreFabrique.offre(code, Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CodeOffreDejaUtilise.class).isThrownBy(() -> offres().ajouter(doublon));
    }

    @Test
    default void doitEnregistrerLaModificationDUneOffre() {
        // Arrange
        Offre offre = OffreFabrique.offre(LocataireFabrique.codeUnique(), Optional.empty());
        offres().ajouter(offre);
        offre.modifier(OffreFabrique.definition("Offre élargie", Optional.of(40)), false);

        // Act
        offres().mettreAJour(offre);

        // Assert
        assertThat(offres().charger(offre.id())).get().usingRecursiveComparison().isEqualTo(offre);
    }

    @Test
    default void doitListerLesOffresTrieesParCodeAvecLeursModulesTries() {
        // Arrange
        String prefixe = LocataireFabrique.codeUnique();
        offres().ajouter(OffreFabrique.offre(prefixe + "-b", Optional.empty()));
        Offre premiere = OffreFabrique.offre(prefixe + "-a", Optional.of(15));
        offres().ajouter(premiere);

        // Act
        List<OffreVue> toutes = lecture().toutes();

        // Assert
        assertThat(toutes).filteredOn(vue -> vue.code().startsWith(prefixe)).extracting(OffreVue::code)
                .containsExactly(prefixe + "-a", prefixe + "-b");
        assertThat(toutes).filteredOn(vue -> vue.id().equals(premiere.id().valeur())).containsExactly(new OffreVue(
                premiere.id().valeur(), prefixe + "-a", "Offre essentielle", List.of("surveillance"), List.of("alerte"), 10, Optional.of(15),
                new TarifVue(new BigDecimal("0.00"), new BigDecimal("0.00"), Map.of())));
    }

    @Test
    default void doitRelierLOffreAuTenantQuiLaSouscrit() {
        // Arrange
        Offre offre = OffreFabrique.offre(LocataireFabrique.codeUnique(), Optional.empty());
        offres().ajouter(offre);
        LocataireId locataire = tenantInscrit();
        boolean avant = offres().estAttribuee(offre.id());

        // Act
        modules().enregistrer(new ModulesLocataire(locataire, Set.of()).souscrire(offre.id(), Set.of(new CodeModule("eclosion"))));

        // Assert
        assertThat(avant).isFalse();
        assertThat(offres().estAttribuee(offre.id())).isTrue();
        assertThat(lecture().souscrite(locataire)).get().extracting(OffreVue::code).isEqualTo(offre.code().valeur());
        assertThat(modules().charger(locataire)).contains(new ModulesLocataire(locataire, Set.of(new CodeModule("eclosion")),
                Optional.of(offre.id())));
    }

    @Test
    default void doitNeRendreAucuneOffrePourUnTenantSansAbonnement() {
        // Act
        Optional<OffreVue> souscrite = lecture().souscrite(tenantInscrit());

        // Assert
        assertThat(souscrite).isEmpty();
        assertThat(lecture().souscrite(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
