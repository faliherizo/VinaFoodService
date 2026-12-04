package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixJpa;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Prix en vigueur lus dans l'historique en ajout seul (ADR 0112) : à la date d'entrée en vigueur, pas la veille. */
class PrixEnVigueurAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private PrixEnVigueur prix;

    @Autowired
    private ListePrixRepository listes;

    @Autowired
    private EntityManager entites;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    void doitRendreLePrixEnVigueurAuJourDeLaListe() {
        // Arrange
        ListePrix liste = appliquee();

        // Act
        Map<ArticleId, Montant> enVigueur = prix.prix(liste.entete().locataire(), Set.of(article(liste)), TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(enVigueur).containsExactly(Map.entry(article(liste), TarificationFabrique.montant("12.5")));
    }

    @Test
    void doitNeRienRendreLaVeilleNiPourAucunArticle() {
        // Arrange
        ListePrix liste = appliquee();

        // Act
        Map<ArticleId, Montant> veille = prix.prix(liste.entete().locataire(), Set.of(article(liste)),
                TarificationFabrique.AUJOURDHUI.minusDays(1));

        // Assert
        assertThat(veille).isEmpty();
        assertThat(prix.prix(liste.entete().locataire(), Set.of(), TarificationFabrique.AUJOURDHUI)).isEmpty();
    }

    @Test
    void doitRelirePrixAjouteParJpa() {
        // Arrange
        ListePrix liste = appliquee();

        // Act
        List<BigDecimal> montants = transactions.execute(statut -> lire(liste.entete().locataire()));

        // Assert
        assertThat(montants).usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("12.5"));
    }

    private List<BigDecimal> lire(LocataireId locataire) {
        portee.appliquer(locataire);
        return entites.createQuery("select p from PrixJpa p where p.locataireId = :l", PrixJpa.class)
                .setParameter("l", locataire.valeur()).getResultStream().map(PrixJpa::montant).toList();
    }

    private ListePrix appliquee() {
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(2, "DN-1", "12.5"));
        listes.ajouter(liste);
        return liste;
    }

    private static ArticleId article(ListePrix liste) {
        return liste.lignes().getFirst().controle().orElseThrow().article().article();
    }
}
