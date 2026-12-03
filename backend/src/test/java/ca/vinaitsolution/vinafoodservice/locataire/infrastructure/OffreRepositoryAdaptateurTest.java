package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffreFabrique;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.OffreRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du catalogue des offres contre PostgreSQL (portée plateforme), et plafond lu dans la portée du tenant (ADR 0020). */
class OffreRepositoryAdaptateurTest extends IntegrationPostgres implements OffreRepositoryContrat {

    @Autowired
    private OffreRepository offres;

    @Autowired
    private OffreLecture lecture;

    @Autowired
    private ModulesLocataireRepository modules;

    @Autowired
    private PlafondLicences plafond;

    @Override
    public OffreRepository offres() {
        return offres;
    }

    @Override
    public OffreLecture lecture() {
        return lecture;
    }

    @Override
    public ModulesLocataireRepository modules() {
        return modules;
    }

    @Override
    public LocataireId tenantInscrit() {
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);
        return new LocataireId(locataire);
    }

    @Test
    void doitLireLePlafondDeLOffreDansLaPorteeDuTenant() {
        // Arrange
        Offre offre = OffreFabrique.offre(LocataireFabrique.codeUnique(), Optional.of(25));
        offres.ajouter(offre);
        LocataireId locataire = tenantInscrit();
        modules.enregistrer(new ModulesLocataire(locataire, Set.of()).souscrire(offre.id(), Set.of()));

        // Act
        Optional<Integer> lu = plafond.plafond(locataire);

        // Assert
        assertThat(lu).contains(25);
    }

    @Test
    void doitNeLireAucunPlafondSansOffreOuSansPlafond() {
        // Arrange
        Offre sansPlafond = OffreFabrique.offre(LocataireFabrique.codeUnique(), Optional.empty());
        offres.ajouter(sansPlafond);
        LocataireId abonne = tenantInscrit();
        modules.enregistrer(new ModulesLocataire(abonne, Set.of()).souscrire(sansPlafond.id(), Set.of()));

        // Act
        Optional<Integer> lu = plafond.plafond(abonne);

        // Assert
        assertThat(lu).isEmpty();
        assertThat(plafond.plafond(tenantInscrit())).isEmpty();
    }
}
