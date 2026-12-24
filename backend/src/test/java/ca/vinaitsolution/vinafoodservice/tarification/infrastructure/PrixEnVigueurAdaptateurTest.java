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
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.enregistrement.PrixEnVigueurEnregistrement;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.PrixJpa;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Autowired
    private PrixDepot depot;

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

    /** VF-87 : 2 503 articles demandés, lus en trois lots ; même résultat que le dépôt lu en une seule requête. */
    @Test
    void doitLireParLotsLeMemeResultatQuEnUneFois() {
        // Arrange
        ListePrix liste = appliqueeTroisArticles();
        Set<ArticleId> demandes = avecInconnus(articles(liste), 2_500);
        Map<UUID, BigDecimal> enUneFois = transactions.execute(statut -> enUneRequete(liste.entete().locataire(), demandes));

        // Act
        Map<ArticleId, Montant> parLots = prix.prix(liste.entete().locataire(), demandes, TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(enUneFois).hasSize(3);
        assertThat(parLots.entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().valeur(),
                entree -> entree.getValue().valeur()))).isEqualTo(enUneFois);
    }

    /** VF-87 : au-delà de 65 535 identifiants, l'adaptateur les sert par lots. */
    @Test
    void doitServirPlusDIdentifiantsQueLaLimiteDuPilote() {
        // Arrange
        ListePrix liste = appliqueeTroisArticles();
        Set<ArticleId> demandes = avecInconnus(articles(liste), 70_000);

        // Act
        Map<ArticleId, Montant> parLots = prix.prix(liste.entete().locataire(), demandes, TarificationFabrique.AUJOURDHUI);

        // Assert
        assertThat(parLots).containsOnlyKeys(articles(liste));
    }

    /** Preuve du défaut corrigé (VF-87) : la même liste lue en une requête est refusée par le pilote PostgreSQL. */
    @Test
    void doitEtreRefuseeParLePiloteEnUneSeuleRequeteAuDelaDe65535Parametres() {
        // Arrange
        ListePrix liste = appliqueeTroisArticles();
        LocataireId locataire = liste.entete().locataire();
        Set<ArticleId> demandes = avecInconnus(articles(liste), 70_000);

        // Act & Assert
        assertThatThrownBy(() -> transactions.execute(statut -> enUneRequete(locataire, demandes)))
                .hasStackTraceContaining("at most 65,535 parameters");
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

    private Map<UUID, BigDecimal> enUneRequete(LocataireId locataire, Set<ArticleId> articles) {
        portee.appliquer(locataire);
        return depot.enVigueur(locataire.valeur(), articles.stream().map(ArticleId::valeur).toList(), TarificationFabrique.AUJOURDHUI)
                .stream().collect(Collectors.toMap(PrixEnVigueurEnregistrement::articleId, PrixEnVigueurEnregistrement::montant));
    }

    private ListePrix appliqueeTroisArticles() {
        ListePrix liste = TarificationFabrique.liste(TarificationFabrique.locataire(), TarificationFabrique.appliquee(1, "DN-1", "12.5"),
                TarificationFabrique.appliquee(2, "DN-2", "7"), TarificationFabrique.appliquee(3, "DN-3", "3.25"));
        listes.ajouter(liste);
        return liste;
    }

    private static Set<ArticleId> articles(ListePrix liste) {
        return liste.lignes().stream().map(ligne -> ligne.controle().orElseThrow().article().article()).collect(Collectors.toSet());
    }

    /** Les articles donnés et {@code nombre} identifiants sans prix. */
    private static Set<ArticleId> avecInconnus(Set<ArticleId> articles, int nombre) {
        Set<ArticleId> demandes = new HashSet<>(articles);
        IntStream.range(0, nombre).forEach(rang -> demandes.add(new ArticleId(UUID.randomUUID())));
        return demandes;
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
