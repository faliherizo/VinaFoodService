package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesContrat;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.ReleveLicencesJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ce que la base montre du registre à travers les entités (VF-69, ADR 0011) : les requêtes n'ont à dessein aucun filtre de tenant, seule
 * la règle d'isolation répond. Et le nombre de requêtes des contrôles joués à chaque appel de l'API.
 */
class PorteeRegistrePostgresTest extends IntegrationPostgres {

    private static final String TENANTS = "select l.id from LocataireJpa l";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId voisin = new LocataireId(UUID.randomUUID());

    @Autowired
    private RegistreLocataires controle;
    @Autowired
    private ModulesInactifs modules;
    @Autowired
    private PlafondLicences plafond;
    @Autowired
    private LocataireLecture console;
    @Autowired
    private ReleveLicencesRepository releves;
    @Autowired
    private PorteeLocataire porteeLocataire;
    @Autowired
    private PorteePlateforme porteePlateforme;
    @Autowired
    private TransactionTemplate transaction;
    @Autowired
    private EntityManager entites;
    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;

    @BeforeEach
    void preparer() {
        Jetons.inscrire(locataire.valeur());
        Jetons.inscrire(voisin.valeur());
        releves.ajouter(RelevesLicencesContrat.releve(locataire, 0, 12));
        mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
        mesures.clear();
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitNeMontrerAUnTenantQueSaLigneDuRegistre() {
        // Act
        List<UUID> visibles = dans(() -> porteeLocataire.appliquer(locataire), TENANTS, UUID.class);

        // Assert
        assertThat(visibles).containsExactly(locataire.valeur());
    }

    @Test
    void doitNeMontrerAucunTenantSansPortee() {
        // Act
        List<UUID> visibles = dans(() -> { }, TENANTS, UUID.class);

        // Assert
        assertThat(visibles).isEmpty();
    }

    @Test
    void doitMontrerALaPlateformeLeRegistreMaisAucuneDonneeDeTenant() {
        // Act
        List<UUID> visibles = dans(porteePlateforme::appliquer, TENANTS, UUID.class);

        // Assert
        assertThat(visibles).contains(locataire.valeur(), voisin.valeur());
        assertThat(dans(porteePlateforme::appliquer, "select count(r) from ReleveLicencesJpa r", Long.class)).containsExactly(0L);
        assertThat(dans(porteePlateforme::appliquer, "select count(c) from CycleMenusJpa c", Long.class)).containsExactly(0L);
    }

    @Test
    void doitControlerLeTenantLAdministrateurEtLesModulesEnUneRequeteChacun() {
        // Act
        boolean estActif = controle.estActif(locataire);

        // Assert
        assertThat(estActif).isTrue();
        assertThat(mesures.getPrepareStatementCount()).isOne();
        assertThat(controle.estAdministrateurInitial(locataire, "inconnu")).isFalse();
        assertThat(modules.modulesInactifs(locataire)).isEmpty();
        assertThat(plafond.plafond(locataire)).isEmpty();
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    void doitListerLeRegistreEnDeuxRequetesSansChargerDEntite() {
        // Act
        int lus = console.lister(new Pagination(1, 2)).elements().size();

        // Assert
        assertThat(lus).isEqualTo(2);
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(2);
        assertThat(mesures.getEntityLoadCount()).isZero();
    }

    /** Les entités ne servent qu'à écrire : leur mappage de lecture est tout de même celui de la table. */
    @Test
    void doitRetrouverUneLigneParSaCle() {
        // Act
        List<Boolean> trouvees = transaction.execute(statut -> {
            porteeLocataire.appliquer(locataire);
            return List.of(entites.find(LocataireJpa.class, locataire.valeur()) != null,
                    entites.find(LocataireJpa.class, voisin.valeur()) != null,
                    entites.find(ReleveLicencesJpa.class, new ReleveLicencesJpa.Cle(locataire.valeur(),
                            RelevesLicencesContrat.LE_1ER_MARS)) != null);
        });

        // Assert
        assertThat(trouvees).containsExactly(true, false, true);
    }

    private <T> List<T> dans(Runnable portee, String requete, Class<T> type) {
        return transaction.execute(statut -> {
            portee.run();
            return entites.createQuery(requete, type).getResultList();
        });
    }
}
