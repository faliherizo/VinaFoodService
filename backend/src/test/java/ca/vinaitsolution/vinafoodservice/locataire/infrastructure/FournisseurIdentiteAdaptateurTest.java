package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReglageFournisseurVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FournisseurFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FournisseurIdentiteContrat;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur.FournisseurIdentiteAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des fournisseurs d'identité contre PostgreSQL réel, et lectures publiées (ADR 0036). */
class FournisseurIdentiteAdaptateurTest extends IntegrationPostgres implements FournisseurIdentiteContrat {

    @Autowired
    private FournisseurIdentiteAdaptateur adaptateur;

    @Override
    public FournisseurIdentiteRepository fournisseurs() {
        return adaptateur;
    }

    @Override
    public LocataireId tenant() {
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        Jetons.inscrire(tenant.valeur());
        return tenant;
    }

    @Test
    void doitTrouverLeTenantParSonEmetteurActif() {
        // Arrange
        FournisseurIdentite fournisseur = FournisseurFabrique.actif(tenant(), "https://idp.exemple.ca/" + UUID.randomUUID());
        adaptateur.enregistrer(fournisseur);

        // Act
        Optional<FournisseurIdentiteVue> vue = adaptateur.actifParEmetteur(fournisseur.adresses().emetteur());

        // Assert
        assertThat(vue).get().extracting(FournisseurIdentiteVue::locataire).isEqualTo(fournisseur.locataire());
        assertThat(adaptateur.actifDuLocataire(fournisseur.locataire())).isEqualTo(vue);
        assertThat(adaptateur.actifParEmetteur("https://inconnu.exemple.ca/")).isEmpty();
    }

    @Test
    void doitNeListerQueLesOrganisationsVisiblesActives() {
        // Arrange
        FournisseurIdentite visible = FournisseurFabrique.visible(tenant(), "https://idp.exemple.ca/" + UUID.randomUUID());
        FournisseurIdentite masquee = FournisseurFabrique.actif(tenant(), "https://idp.exemple.ca/" + UUID.randomUUID());
        adaptateur.enregistrer(visible);
        adaptateur.enregistrer(masquee);

        // Act
        List<String> codes = adaptateur.visibles().stream().map(OrganisationListeeVue::code).toList();

        // Assert
        assertThat(codes).contains("t-" + visible.locataire().valeur().toString().replace("-", ""))
                .doesNotContain("t-" + masquee.locataire().valeur().toString().replace("-", ""));
    }

    @Test
    void doitIgnorerUnFournisseurInactifSaufALaConsole() {
        // Arrange
        FournisseurIdentite inactif = FournisseurFabrique.fournisseur(tenant(), "https://idp.exemple.ca/" + UUID.randomUUID(), false);
        adaptateur.enregistrer(inactif);

        // Act
        Optional<FournisseurIdentiteVue> vue = adaptateur.actifParEmetteur(inactif.adresses().emetteur());

        // Assert
        assertThat(vue).isEmpty();
        assertThat(adaptateur.actifDuLocataire(inactif.locataire())).isEmpty();
        assertThat(adaptateur.duLocataire(inactif.locataire())).get().extracting(ReglageFournisseurVue::estActif).isEqualTo(false);
    }
}
