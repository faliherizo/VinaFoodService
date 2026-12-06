package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Abonné de l'inventaire à la demande de traiteur servie, sur PostgreSQL réel (VF-30, ADR 0145) : un mets sort ses ingrédients à
 * l'échelle des portions, une denrée sort dans son unité ({@code SORTIE_TRAITEUR}) ; l'événement rejoué n'écrit rien.
 */
class ConsignationTraiteurTest extends IntegrationPostgres {

    private static final Instant SERVIE = Instant.parse("2026-12-07T17:00:00Z");

    @Autowired
    private ApplicationEventPublisher publication;

    private CoutJeuEssai jeu;
    private LocataireId locataire;

    @BeforeEach
    void preparerLeTenant() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        locataire = new LocataireId(jeu.locataire);
    }

    @Test
    void doitSortirLesIngredientsDuMetsEtLaDenreeUneSeuleFois() {
        // Arrange
        UUID demande = UUID.randomUUID();
        DemandeTraiteurServie servie = servie(demande, List.of(mets(0, jeu.saute, "20"), denree(1, jeu.poulet, "2", jeu.kg)));
        publication.publishEvent(servie);

        // Act
        publication.publishEvent(servie);

        // Assert
        assertThat(quantite(jeu.poulet)).isEqualByComparingTo("-5");
        assertThat(quantite(jeu.lait)).isEqualByComparingTo("-0.6");
        assertThat(mouvements()).hasSize(3).allSatisfy(mouvement -> assertThat(mouvement).containsEntry("nature", "SORTIE_TRAITEUR")
                .containsEntry("origine_type", "TRAITEUR").containsEntry("auteur", "chef-essai"));
        assertThat(mouvements()).extracting(mouvement -> mouvement.get("origine_id")).containsOnly(
                UUID.nameUUIDFromBytes(("traiteur:" + demande + ":0").getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                UUID.nameUUIDFromBytes(("traiteur:" + demande + ":1").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Test
    void doitLaisserDeCoteCeQueLInventaireNeTientPas() {
        // Arrange
        DemandeTraiteurServie servie = servie(UUID.randomUUID(), List.of(mets(0, jeu.pouding, "10"), mets(1, UUID.randomUUID(), "10"),
                denree(2, jeu.farineRetiree, "1", jeu.kg), denree(3, jeu.poulet, "0", jeu.kg)));

        // Act
        publication.publishEvent(servie);

        // Assert
        assertThat(mouvements()).isEmpty();
    }

    private DemandeTraiteurServie servie(UUID demande, List<DemandeTraiteurServie.ArticleServi> articles) {
        return new DemandeTraiteurServie(locataire, demande, jeu.site, articles, new DemandeTraiteurServie.Service("chef-essai", SERVIE));
    }

    private static DemandeTraiteurServie.ArticleServi mets(int rang, UUID recette, String portions) {
        return new DemandeTraiteurServie.ArticleServi(rang, "METS", recette, new BigDecimal(portions), Optional.empty());
    }

    private static DemandeTraiteurServie.ArticleServi denree(int rang, UUID denree, String quantite, UUID unite) {
        return new DemandeTraiteurServie.ArticleServi(rang, "DENREE", denree, new BigDecimal(quantite), Optional.of(unite));
    }

    private List<Map<String, Object>> mouvements() {
        return proprietaire().sql("SELECT denree_id, nature, quantite, origine_type, origine_id, auteur FROM inventaire.mouvement "
                + "WHERE locataire_id = :t").param("t", jeu.locataire).query().listOfRows();
    }

    private BigDecimal quantite(UUID denree) {
        return proprietaire().sql("SELECT coalesce(sum(quantite), 0) FROM inventaire.mouvement WHERE locataire_id = :t AND denree_id = :d")
                .param("t", jeu.locataire).param("d", denree).query(BigDecimal.class).single();
    }
}
