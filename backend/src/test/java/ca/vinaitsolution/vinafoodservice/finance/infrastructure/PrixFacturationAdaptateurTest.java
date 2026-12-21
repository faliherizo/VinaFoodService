package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Couche anticorruption vers la tarification (VF-21, ADR 0147) : le prix convenu au contrat l'emporte, avec sa tolérance ; à défaut,
 * le prix de liste en vigueur au jour de livraison, sans tolérance propre.
 */
class PrixFacturationAdaptateurTest extends IntegrationPostgres {

    private static final LocalDate LIVRAISON = LocalDate.of(2026, 11, 30);

    @Autowired
    private PrixFacturation prix;

    private CoutJeuEssai jeu;
    private PrixFacturation.Achat achat;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        achat = new PrixFacturation.Achat(new FournisseurId(jeu.nord), new SiteId(jeu.site), LIVRAISON);
        proprietaire().sql("""
                INSERT INTO tarification.prix_convenu (locataire_id, contrat_id, article_id, rang, denree_id, code_produit, designation,
                                                       format, prix, tolerance)
                SELECT c.locataire_id, c.id, :article, 1, :denree, 'N-44120', 'Poitrine de poulet', 'Caisse de 18', 88.0000, 2.00
                FROM tarification.contrat c WHERE c.locataire_id = :t AND c.numero = 'CA-NORD'
                """).param("t", jeu.locataire).param("article", jeu.pouletNord).param("denree", jeu.poulet).update();
    }

    @Test
    void doitPreferLePrixConvenuAuContratEtRetomberSurLaListeDePrix() {
        // Act
        Map<UUID, PrixReference> references = prix.prix(new LocataireId(jeu.locataire), achat, Set.of(jeu.pouletNord, jeu.laitNord));

        // Assert
        assertThat(references).hasSize(2);
        assertThat(references.get(jeu.pouletNord)).satisfies(reference -> {
            assertThat(reference.prix()).isEqualByComparingTo("88");
            assertThat(reference.source()).isEqualTo(SourcePrixConvenu.CONTRAT);
            assertThat(reference.tolerancePourcentage()).hasValueSatisfying(tolerance -> assertThat(tolerance).isEqualByComparingTo("2"));
            assertThat(reference.accord()).contains("CA-NORD");
            assertThat(reference.estConvenu()).isTrue();
        });
        assertThat(references.get(jeu.laitNord)).satisfies(reference -> {
            assertThat(reference.prix()).isEqualByComparingTo("21.40");
            assertThat(reference.source()).isEqualTo(SourcePrixConvenu.LISTE_PRIX);
            assertThat(reference.tolerancePourcentage()).isEmpty();
            assertThat(reference.accord()).isEmpty();
            assertThat(reference.estConvenu()).isFalse();
        });
    }

    @Test
    void doitSePasserDeLaListeDePrixQuandToutEstConvenu() {
        // Act
        Map<UUID, PrixReference> references = prix.prix(new LocataireId(jeu.locataire), achat, Set.of(jeu.pouletNord));

        // Assert
        assertThat(references).containsExactly(Map.entry(jeu.pouletNord,
                new PrixReference(new BigDecimal("88.0000"), SourcePrixConvenu.CONTRAT, Optional.of(new BigDecimal("2.00")),
                        Optional.of("CA-NORD"))));
    }

    @Test
    void doitTaireUnArticleSansPrixHorsDuContratEtAvantLaListe() {
        // Arrange
        PrixFacturation.Achat avantTout = new PrixFacturation.Achat(new FournisseurId(jeu.nord), new SiteId(jeu.site),
                LocalDate.of(2025, 6, 1));

        // Act
        Map<UUID, PrixReference> references = prix.prix(new LocataireId(jeu.locataire), avantTout, Set.of(jeu.pouletNord));

        // Assert
        assertThat(references).isEmpty();
    }
}
