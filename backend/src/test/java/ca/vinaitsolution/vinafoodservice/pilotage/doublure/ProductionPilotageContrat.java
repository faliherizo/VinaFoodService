package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat du port {@link ProductionPilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP). */
public interface ProductionPilotageContrat {

    LocalDate JOUR = LocalDate.of(2026, 10, 14);
    Periode OCTOBRE = new Periode(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    /** Portions servies d'un mets à un repas d'un site un jour. */
    record Servi(UUID site, LocalDate jour, UUID typeRepas, UUID recette, String nom, BigDecimal portions) {
    }

    /** Perte en vigueur d'un mets ou d'une denrée, avec sa valeur figée facultative, sa catégorie et sa cause (VF-98). */
    record Perdu(UUID site, LocalDate jour, Optional<UUID> typeRepas, UUID objet, Detail detail, Classement classement) {

        /** Catégorie et cause des essais qui ne les distinguent pas. */
        public static final Classement COMMUN = new Classement(UUID.fromString("00000000-0000-0000-0000-00000000ca7e"),
                UUID.fromString("00000000-0000-0000-0000-0000000ca05e"));

        /** Catégorie et cause de la perte. */
        public record Classement(UUID categorie, UUID cause) {
        }

        /** Nature, nom, quantité, valeur et valeur partielle. */
        public record Detail(boolean estUnMets, String nom, BigDecimal quantite, Optional<BigDecimal> valeur, boolean estPartielle) {
        }

        boolean estUnMets() {
            return detail.estUnMets();
        }

        PerteObjetVue.Classement vue() {
            return new PerteObjetVue.Classement(classement.categorie(), classement.cause());
        }

        String nom() {
            return detail.nom();
        }

        BigDecimal quantite() {
            return detail.quantite();
        }

        Optional<BigDecimal> valeur() {
            return detail.valeur();
        }

        boolean estPartielle() {
            return detail.estPartielle();
        }
    }

    ProductionPilotage production();

    /** Prépare un tenant (sites, références) et rend son identifiant. */
    LocataireId tenant(Set<UUID> sites);

    void servir(LocataireId locataire, Servi servi);

    void perdre(LocataireId locataire, Perdu perdu);

    @Test
    default void doitAgregerLesPortionsServiesDeLaFenetreParSiteRepasEtMets() {
        // Arrange
        UUID site = UUID.randomUUID();
        UUID autreSite = UUID.randomUUID();
        UUID diner = UUID.randomUUID();
        UUID recette = UUID.randomUUID();
        LocataireId locataire = tenant(Set.of(site, autreSite));
        LocataireId autre = tenant(Set.of(site));
        servir(locataire, new Servi(site, JOUR, diner, recette, "Poulet", new BigDecimal("50")));
        servir(locataire, new Servi(site, JOUR.plusDays(1), diner, recette, "Poulet", new BigDecimal("40")));
        servir(locataire, new Servi(site, LocalDate.of(2026, 11, 1), diner, recette, "Poulet", new BigDecimal("99")));
        servir(locataire, new Servi(autreSite, JOUR, diner, recette, "Poulet", new BigDecimal("7")));
        servir(autre, new Servi(site, JOUR, diner, recette, "Poulet", new BigDecimal("3")));

        // Act
        List<MetsServiVue> servis = production().servis(locataire, new CriteresFenetre(Set.of(site), OCTOBRE));

        // Assert
        assertThat(servis).hasSize(1);
        assertThat(servis.getFirst().portions()).isEqualByComparingTo("90");
        assertThat(servis.getFirst().nom()).isEqualTo("Poulet");
        assertThat(servis.getFirst().typeRepasId()).isEqualTo(diner);
        assertThat(production().servis(locataire, new CriteresFenetre(Set.of(), OCTOBRE))).isEmpty();
    }

    @Test
    default void doitAgregerLesPertesParObjetEtCompterCellesSansValeur() {
        // Arrange
        UUID site = UUID.randomUUID();
        UUID mets = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        LocataireId locataire = tenant(Set.of(site));
        perdre(locataire, new Perdu(site, JOUR, Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("3"),
                Optional.of(new BigDecimal("4.50")), false), Perdu.COMMUN));
        perdre(locataire, new Perdu(site, JOUR.plusDays(2), Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("2"),
                Optional.of(new BigDecimal("3.00")), true), Perdu.COMMUN));
        perdre(locataire, new Perdu(site, JOUR, Optional.empty(), denree, new Perdu.Detail(false, "Tofu", new BigDecimal("1.5"),
                Optional.empty(), false), Perdu.COMMUN));

        // Act
        List<PerteObjetVue> pertes = production().pertes(locataire, new CriteresFenetre(Set.of(site), OCTOBRE));

        // Assert
        assertThat(pertes).hasSize(2);
        PerteObjetVue pouding = pertes.stream().filter(perte -> perte.objetId().equals(mets)).findFirst().orElseThrow();
        assertThat(pouding.pertes().valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("7.50"));
        assertThat(pouding.pertes().portions()).isEqualByComparingTo("5");
        assertThat(pouding.pertes().estPartielle()).isTrue();
        assertThat(pouding.typeRepasId()).isEmpty();
        PerteObjetVue tofu = pertes.stream().filter(perte -> perte.objetId().equals(denree)).findFirst().orElseThrow();
        assertThat(tofu.pertes().valeur()).isEmpty();
        assertThat(tofu.pertes().portions()).isEqualByComparingTo("0");
        assertThat(tofu.pertes().nonValorisees()).isEqualTo(1);
        assertThat(production().pertes(locataire, new CriteresFenetre(Set.of(), OCTOBRE))).isEmpty();
    }

    @Test
    default void doitEcarterLesPortionsServiesDesRepasExclusDesCalculs() {
        // Arrange
        UUID site = UUID.randomUUID();
        UUID diner = UUID.randomUUID();
        UUID souper = UUID.randomUUID();
        UUID recette = UUID.randomUUID();
        LocataireId locataire = tenant(Set.of(site));
        servir(locataire, new Servi(site, JOUR, diner, recette, "Poulet", new BigDecimal("50")));
        servir(locataire, new Servi(site, JOUR.plusDays(1), diner, recette, "Poulet", new BigDecimal("40")));
        servir(locataire, new Servi(site, JOUR, souper, recette, "Poulet", new BigDecimal("30")));

        // Act
        List<MetsServiVue> servis = production().servis(locataire, new CriteresFenetre(Set.of(site), OCTOBRE,
                Set.of(new CriteresFenetre.RepasExclu(site, JOUR, diner))));

        // Assert
        assertThat(servis).extracting(MetsServiVue::typeRepasId, servi -> servi.portions().intValueExact())
                .containsExactlyInAnyOrder(tuple(diner, 40), tuple(souper, 30));
    }

    @Test
    default void doitAgregerLesPertesParCategorieEtParCause() {
        // Arrange
        UUID site = UUID.randomUUID();
        UUID mets = UUID.randomUUID();
        UUID refus = UUID.randomUUID();
        Perdu.Classement retours = new Perdu.Classement(Perdu.COMMUN.categorie(), refus);
        LocataireId locataire = tenant(Set.of(site));
        perdre(locataire, new Perdu(site, JOUR, Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("3"),
                Optional.of(new BigDecimal("4.50")), false), Perdu.COMMUN));
        perdre(locataire, new Perdu(site, JOUR.plusDays(1), Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("2"),
                Optional.of(new BigDecimal("3.00")), false), retours));
        perdre(locataire, new Perdu(site, JOUR.plusDays(2), Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("1"),
                Optional.of(new BigDecimal("1.50")), false), retours));

        // Act
        List<PerteObjetVue> pertes = production().pertes(locataire, new CriteresFenetre(Set.of(site), OCTOBRE));

        // Assert
        assertThat(pertes).extracting(perte -> perte.classement().causeId(), perte -> perte.pertes().portions().intValueExact())
                .containsExactlyInAnyOrder(tuple(Perdu.COMMUN.cause(), 3), tuple(refus, 3));
        assertThat(pertes).allSatisfy(perte -> assertThat(perte.classement().categorieId()).isEqualTo(Perdu.COMMUN.categorie()));
    }
}
