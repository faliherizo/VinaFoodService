package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur.LotRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.ImputationLotJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.LigneComptageJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.PriseJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.RetraitCongelationJpa;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Correspondance des entités écrites seulement (VF-72) : chaque ligne écrite par son port se relit par JPA dans le tenant qui l'a
 * écrite. Hibernate lit alors toutes les colonnes de l'entité : une colonne mal nommée ou d'un type illisible ferait échouer la
 * lecture. Les valeurs écrites sont éprouvées par les contrats des ports et par {@code LecturesInventairePostgresTest}.
 */
class EntitesInventaireJpaTest extends IntegrationPostgres {

    private static final UUID IMPUTATION = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final Ecriture ecriture = LotsFabrique.ecriture(locataire, InventaireFabrique.site());

    @Autowired
    private LotRepository lots;
    @Autowired
    private CongelationRepository congelations;
    @Autowired
    private PriseInventaireRepository prises;
    @Autowired
    private EntityManager entites;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private PlatformTransactionManager transactions;

    @Test
    void doitRelireParJpaLImputationDUnLot() {
        // Arrange
        Lot lot = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), LotsFabrique.JOUR);
        lots.ajouter(lot);
        lots.imputer(new ImputationsLots(ecriture, List.of(new ImputationLot(lot.id(), BigDecimal.TEN, RaisonImputation.CREATION,
                Optional.empty()))));

        // Act
        List<ImputationLotJpa> lues = duTenant(ImputationLotJpa.class);

        // Assert
        assertThat(lues).hasSize(1);
    }

    @Test
    void doitRelireParJpaLeRetraitDUneInscription() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "4");
        congelations.ajouter(congelation);
        congelations.retirer(new RetraitCongelation(UUID.randomUUID(), congelation.id(), BigDecimal.ONE, ecriture));

        // Act
        List<RetraitCongelationJpa> lus = duTenant(RetraitCongelationJpa.class);

        // Assert
        assertThat(lus).hasSize(1);
    }

    @Test
    void doitRelireParJpaUnePriseCommencee() {
        // Arrange
        prises.ajouter(InventaireFabrique.prise(locataire, ecriture.site(), List.of(InventaireFabrique.denree())));

        // Act
        List<PriseJpa> lues = duTenant(PriseJpa.class);

        // Assert
        assertThat(lues).hasSize(1);
    }

    @Test
    void doitRelireParJpaLesLignesACompterDUnePrise() {
        // Arrange
        prises.ajouter(InventaireFabrique.prise(locataire, ecriture.site(), List.of(InventaireFabrique.denree(),
                InventaireFabrique.denree())));

        // Act
        List<LigneComptageJpa> lues = duTenant(LigneComptageJpa.class);

        // Assert
        assertThat(lues).hasSize(2);
    }

    @Test
    void doitIdentifierLImputationParLeGenerateurInjecte() {
        // Arrange
        Lot lot = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), LotsFabrique.JOUR);
        lots.ajouter(lot);
        LotRepositoryAdaptateur fixe = new LotRepositoryAdaptateur(entites, portee, () -> IMPUTATION);
        ImputationsLots imputations = new ImputationsLots(ecriture, List.of(new ImputationLot(lot.id(), BigDecimal.TEN,
                RaisonImputation.CREATION, Optional.empty())));

        // Act
        new TransactionTemplate(transactions).executeWithoutResult(etat -> fixe.imputer(imputations));

        // Assert
        assertThat(duTenant(ImputationLotJpa.class)).singleElement()
                .extracting(lue -> entites.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(lue))
                .isEqualTo(new ImputationLotJpa.Cle(locataire.valeur(), IMPUTATION));
    }

    private <T> List<T> duTenant(Class<T> entite) {
        return new TransactionTemplate(transactions).execute(etat -> {
            portee.appliquer(locataire);
            return entites.createQuery("select e from " + entite.getSimpleName() + " e where e.locataireId = :locataire", entite)
                    .setParameter("locataire", locataire.valeur()).getResultList();
        });
    }
}
