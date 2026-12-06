package ca.vinaitsolution.vinafoodservice.production.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.production.application.commande.CorrigerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerPerteCommande;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.DenreeProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.PerteEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.production.doublure.BancProduction;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Registre des pertes et ses corrections (VF-13, CA-5 à CA-7 ; EF-46, EF-50, EF-63). */
class PertesTest {

    private static final String P = "production.perte.";

    private final BancProduction banc = new BancProduction();

    @Test
    void doitInscrireUnePerteDeMetsValoriseeAuCoutDeRevient() {
        // Arrange
        banc.sources.couter(banc.pouding, "3.20", true);
        EnregistrerPerteCommande commande = perteMets("3", false);

        // Act
        PerteId id = banc.perte().traiter(commande);

        // Assert
        Perte inscrite = banc.registres.parId(banc.locataire, id).orElseThrow();
        assertThat(inscrite.evaluation().valorisation()).contains(new Valorisation(new BigDecimal("9.60"), true));
        assertThat(inscrite.constat().objet().nom()).isEqualTo("Pouding aux biscuits");
        assertThat(inscrite.classement().commentaire()).isEmpty();
        assertThat(banc.publies).singleElement().isInstanceOfSatisfying(PerteEnregistree.class, evenement -> {
            assertThat(evenement.objet()).isEqualTo(new PerteEnregistree.Objet("METS", banc.pouding.valeur(), new BigDecimal("3"),
                    Optional.empty()));
            assertThat(evenement.classement().valeur()).contains(new BigDecimal("9.60"));
            assertThat(evenement.corrige()).isEmpty();
        });
    }

    @Test
    void doitInscrireUnePerteDeDenreeDansSonUniteSansValeur() {
        // Arrange
        DenreeProductionVue tofu = banc.sources.inscrireDenree("Tofu ferme", false);
        EnregistrerPerteCommande commande = new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR.minusDays(90)), Optional.empty(),
                new EnregistrerPerteCommande.Objet("DENREE", Optional.of(tofu.id())), new BigDecimal("1.5")),
                new EnregistrerPerteCommande.Classement(Optional.of(banc.retours), Optional.of(banc.refus),
                        Optional.of(banc.chambreFroide), " Périmé "), false, CHEF);

        // Act
        PerteId id = banc.perte().traiter(commande);

        // Assert
        Perte inscrite = banc.registres.parId(banc.locataire, id).orElseThrow();
        assertThat(inscrite.constat().objet().unite()).hasValueSatisfying(unite ->
                assertThat(unite.valeur()).isEqualTo(tofu.unitePrincipaleId()));
        assertThat(inscrite.evaluation().valorisation()).isEmpty();
        assertThat(inscrite.classement().commentaire()).hasValueSatisfying(commentaire ->
                assertThat(commentaire.valeur()).isEqualTo("Périmé"));
        assertThat(inscrite.classement().lieu()).isPresent();
    }

    @Test
    void doitRapporterLesErreursDeLaPerteEnUneFois() {
        // Arrange
        UUID retiree = banc.sources.designer(ReferencesProduction.ROLE_CATEGORIES, "ANCIENNE", false);
        EnregistrerPerteCommande commande = new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(
                Optional.of(UUID.randomUUID()), Optional.empty(), Optional.of(UUID.randomUUID()),
                new EnregistrerPerteCommande.Objet("PLAT", Optional.empty()), BigDecimal.ZERO),
                new EnregistrerPerteCommande.Classement(Optional.of(retiree), Optional.empty(), Optional.of(UUID.randomUUID()),
                        "c".repeat(501)), false, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.perte().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("siteId", P + "site-inconnu"), new ErreurChamp("jour", P + "jour-requis"),
                        new ErreurChamp("typeRepasId", P + "type-repas-inconnu"), new ErreurChamp("objet.nature", P + "nature-inconnue"),
                        new ErreurChamp("quantite", P + "quantite-invalide"), new ErreurChamp("categorieId", P + "categorie-inconnue"),
                        new ErreurChamp("causeId", P + "cause-inconnue"), new ErreurChamp("commentaire", P + "commentaire-invalide"));
    }

    @Test
    void doitRefuserUnObjetInconnuUnLieuDUnAutreSiteEtUnJourAVenir() {
        // Arrange
        UUID autreLieu = banc.sources.ranger(banc.sources.ouvrir(), "Garde-manger");
        EnregistrerPerteCommande commande = new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR.plusDays(1)), Optional.empty(),
                new EnregistrerPerteCommande.Objet("DENREE", Optional.of(UUID.randomUUID())), BigDecimal.ONE),
                new EnregistrerPerteCommande.Classement(Optional.of(banc.retours), Optional.of(banc.refus), Optional.of(autreLieu), null),
                false, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.perte().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("jour", P + "jour-hors-bornes"), new ErreurChamp("objet.id", P + "objet-inconnu"),
                        new ErreurChamp("lieuId", P + "lieu-inconnu"));
    }

    @Test
    void doitRefuserUnMetsSansIdentifiant() {
        // Arrange
        EnregistrerPerteCommande commande = new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(banc.diner),
                new EnregistrerPerteCommande.Objet("METS", Optional.empty()), BigDecimal.ONE),
                new EnregistrerPerteCommande.Classement(Optional.of(banc.retours), Optional.of(banc.refus), Optional.empty(), null),
                false, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.perte().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("objet.id", P + "objet-inconnu"));
    }

    @Test
    void doitDemanderConfirmationDUnePerteQuiDepasseLaProduction() {
        // Arrange
        produire("40");
        EnregistrerPerteCommande commande = perteMets("41", false);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.perte().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("quantite", P + "depasse-production"));
    }

    @Test
    void doitRetenirLaConfirmationDuDepassement() {
        // Arrange
        produire("40");

        // Act
        PerteId id = banc.perte().traiter(perteMets("41", true));

        // Assert
        assertThat(banc.registres.parId(banc.locataire, id).orElseThrow().evaluation()).isEqualTo(new Perte.Evaluation(Optional.empty(),
                true));
    }

    @Test
    void doitCorrigerUnePerteParUneNouvelleEcritureMotivee() {
        // Arrange
        PerteId perte = banc.perte().traiter(perteMets("3", false));
        UUID autreCause = banc.sources.designer(ReferencesProduction.ROLE_CAUSES, "SURPRODUCTION", true);
        banc.publies.clear();

        // Act
        PerteId correction = banc.correction().traiter(correction(perte, "0", autreCause, "Erreur de saisie"));

        // Assert
        Perte corrigee = banc.registres.parId(banc.locataire, correction).orElseThrow();
        assertThat(corrigee.correction()).hasValueSatisfying(motif -> assertThat(motif.corrigee()).isEqualTo(perte));
        assertThat(corrigee.classement().cause().valeur()).isEqualTo(autreCause);
        assertThat(banc.registres.estCorrigee(banc.locataire, perte)).isTrue();
        assertThat(banc.publies).singleElement().isInstanceOfSatisfying(PerteEnregistree.class,
                evenement -> assertThat(evenement.corrige()).contains(perte.valeur()));
    }

    @Test
    void doitRefuserDeCorrigerUnePerteDejaCorrigee() {
        // Arrange
        PerteId perte = banc.perte().traiter(perteMets("3", false));
        banc.correction().traiter(correction(perte, "2", banc.refus, "Recompte"));
        CorrigerPerteCommande seconde = correction(perte, "1", banc.refus, "Recompte");

        // Act & Assert
        assertThatExceptionOfType(PerteDejaCorrigee.class).isThrownBy(() -> banc.correction().traiter(seconde));
    }

    @Test
    void doitRendreIntrouvableUnePerteHorsDeLaPorteeDEcriture() {
        // Arrange
        PerteId perte = banc.perte().traiter(perteMets("3", false));
        banc.restrictions.put(PermissionProduction.ENREGISTRER.code(), Set.of());
        CorrigerPerteCommande commande = correction(perte, "2", banc.refus, "Recompte");

        // Act & Assert
        assertThatExceptionOfType(PerteIntrouvable.class).isThrownBy(() -> banc.correction().traiter(commande));
    }

    @Test
    void doitRendreIntrouvableUnePerteInconnue() {
        // Arrange
        CorrigerPerteCommande commande = correction(new PerteId(UUID.randomUUID()), "2", banc.refus, "Recompte");

        // Act & Assert
        assertThatExceptionOfType(PerteIntrouvable.class).isThrownBy(() -> banc.correction().traiter(commande));
    }

    @Test
    void doitRapporterLesErreursDeLaCorrection() {
        // Arrange
        PerteId perte = banc.perte().traiter(perteMets("3", false));
        CorrigerPerteCommande commande = new CorrigerPerteCommande(banc.locataire, perte, new CorrigerPerteCommande.Rectification(
                new BigDecimal("-1"), Optional.empty(), Optional.of(UUID.randomUUID()), " "), false, CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.correction().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("quantite", P + "quantite-invalide"), new ErreurChamp("categorieId", P + "categorie-inconnue"),
                        new ErreurChamp("causeId", P + "cause-inconnue"), new ErreurChamp("motif", P + "motif-invalide"));
    }

    @Test
    void doitReevaluerLeDepassementALaCorrection() {
        // Arrange
        produire("40");
        PerteId perte = banc.perte().traiter(perteMets("3", false));
        CorrigerPerteCommande commande = correction(perte, "45", banc.refus, "Recompte du bac");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.correction().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("quantite", P + "depasse-production"));
    }

    private void produire(String produite) {
        banc.production().traiter(new EnregistrerProductionCommande(banc.locataire, new EnregistrerProductionCommande.Repas(
                Optional.of(banc.camp.valeur()), Optional.of(JOUR), Optional.of(banc.diner)),
                List.of(new EnregistrerProductionCommande.Ligne(Optional.of(banc.pouding.valeur()), new BigDecimal(produite),
                        new BigDecimal(produite), null, null)), CHEF));
    }

    private EnregistrerPerteCommande perteMets(String portions, boolean confirmer) {
        return new EnregistrerPerteCommande(banc.locataire, new EnregistrerPerteCommande.Constat(Optional.of(banc.camp.valeur()),
                Optional.of(JOUR), Optional.of(banc.diner), new EnregistrerPerteCommande.Objet("METS", Optional.of(banc.pouding.valeur())),
                new BigDecimal(portions)), new EnregistrerPerteCommande.Classement(Optional.of(banc.retours), Optional.of(banc.refus),
                Optional.empty(), "  "), confirmer, CHEF);
    }

    private CorrigerPerteCommande correction(PerteId perte, String quantite, UUID cause, String motif) {
        return new CorrigerPerteCommande(banc.locataire, perte, new CorrigerPerteCommande.Rectification(new BigDecimal(quantite),
                Optional.of(banc.retours), Optional.of(cause), motif), false, CHEF);
    }
}
