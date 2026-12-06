package ca.vinaitsolution.vinafoodservice.production.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.PerteEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.ProductionEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.SurplusDisponible;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteDejaCorrigee;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.PerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.service.DepassementProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantite;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantites;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Agrégats, service et événements du module production (VF-13, EF-45, EF-46, EF-50, EF-63). */
class EntitesProductionTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId site = ProductionFabrique.site();
    private final TypeRepasId diner = ProductionFabrique.typeRepas();
    private final Repas repas = ProductionFabrique.repas(site, diner);

    @Test
    void doitCorrigerUneProductionEnConservantSonIdentite() {
        // Arrange
        Production production = ProductionFabrique.production(locataire, repas, ProductionFabrique.recette(),
                quantites("60", null, null));
        Optional<Motif> motif = Optional.of(new Motif("Livraison en retard"));

        // Act
        Production corrigee = production.corrigee(quantites("60", "80", "70"), motif, ProductionFabrique.saisie());

        // Assert
        assertThat(corrigee.id()).isEqualTo(production.id());
        assertThat(corrigee.mets()).isEqualTo(production.mets());
        assertThat(corrigee.quantites()).isEqualTo(quantites("60", "80", "70"));
        assertThat(corrigee.motifEcart()).isEqualTo(motif);
    }

    @Test
    void doitRefuserUnSurplusSansPortions() {
        // Arrange
        Surplus.Mets mets = new Surplus.Mets(repas, ProductionFabrique.recette(), "Poulet");
        Surplus.Conservation conservation = new Surplus.Conservation(JOUR, new LieuId(UUID.randomUUID()), "Chambre froide");
        Quantite zero = quantite("0");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Surplus(new SurplusId(UUID.randomUUID()), locataire, mets, zero, conservation, Optional.empty(),
                        ProductionFabrique.saisie()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portions", "production.surplus.portions-invalides"));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 31})
    void doitRefuserUneDateLimiteHorsDuMois(int jours) {
        // Arrange
        Surplus.Mets mets = new Surplus.Mets(repas, ProductionFabrique.recette(), "Poulet");
        Surplus.Conservation conservation = new Surplus.Conservation(JOUR.plusDays(jours), new LieuId(UUID.randomUUID()), "Frigo");
        Quantite portions = quantite("4");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Surplus(new SurplusId(UUID.randomUUID()), locataire, mets, portions, conservation, Optional.empty(),
                        ProductionFabrique.saisie()))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("utiliserAuPlusTard", "production.surplus.limite-invalide"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 30})
    void doitAccepterUneDateLimiteDuJourAuTrentiemeJour(int jours) {
        // Arrange
        Surplus.Conservation conservation = new Surplus.Conservation(JOUR.plusDays(jours), new LieuId(UUID.randomUUID()), "Frigo");

        // Act
        Surplus surplus = new Surplus(new SurplusId(UUID.randomUUID()), locataire, new Surplus.Mets(repas, ProductionFabrique.recette(),
                "Poulet"), quantite("4"), conservation, Optional.empty(), ProductionFabrique.saisie());

        // Assert
        assertThat(surplus.conservation().utiliserAuPlusTard()).isEqualTo(JOUR.plusDays(jours));
    }

    @Test
    void doitRefuserUnePerteNulleQuiNeCorrigeRien() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ProductionFabrique.perteDenree(locataire, site, "0"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("quantite", "production.perte.quantite-invalide"));
    }

    @Test
    void doitCorrigerUnePerteParUneNouvelleEcritureQuiPeutLAnnuler() {
        // Arrange
        Perte perte = ProductionFabrique.perteMets(locataire, site, "3");
        PerteId nouvelle = new PerteId(UUID.randomUUID());
        Perte.Rectification rectification = new Perte.Rectification(quantite("0"), new CategoriePerteId(UUID.randomUUID()),
                new CausePerteId(UUID.randomUUID()), new Motif("Erreur de saisie"));
        Perte.Evaluation evaluation = new Perte.Evaluation(Optional.empty(), false);

        // Act
        Perte correction = perte.corrigee(nouvelle, rectification, evaluation, ProductionFabrique.saisie());

        // Assert
        assertThat(correction.id()).isEqualTo(nouvelle);
        assertThat(correction.constat().quantite().estNulle()).isTrue();
        assertThat(correction.constat().objet()).isEqualTo(perte.constat().objet());
        assertThat(correction.constat().repas()).isEqualTo(perte.constat().repas());
        assertThat(correction.classement().categorie()).isEqualTo(rectification.categorie());
        assertThat(correction.classement().cause()).isEqualTo(rectification.cause());
        assertThat(correction.classement().lieu()).isEqualTo(perte.classement().lieu());
        assertThat(correction.correction()).contains(new Perte.Correction(perte.id(), rectification.motif()));
        assertThat(correction.evaluation()).isEqualTo(evaluation);
    }

    @Test
    void doitDonnerLesParametresParDefautALaVersionZero() {
        // Act
        ParametresProduction parametres = ParametresProduction.parDefaut(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.reglage()).isEqualTo(new ParametresProduction.Reglage(new SeuilEcart(10), new DureeConservation(2)));
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRemplacerLeReglageSurLaVersionLue() {
        // Arrange
        ParametresProduction parametres = ParametresProduction.parDefaut(locataire);
        ParametresProduction.Reglage nouveau = new ParametresProduction.Reglage(new SeuilEcart(15), new DureeConservation(3));

        // Act
        parametres.remplacer(nouveau, new Modification(VersionAgregat.INITIALE, CHEF, Instant.EPOCH.plusSeconds(60)));

        // Assert
        assertThat(parametres.reglage()).isEqualTo(nouveau);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(parametres.revision().auteur()).contains(CHEF);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresProduction parametres = ParametresProduction.parDefaut(locataire);
        ParametresProduction.Reglage nouveau = new ParametresProduction.Reglage(new SeuilEcart(15), new DureeConservation(3));
        Modification perimee = new Modification(new VersionAgregat(3), CHEF, Instant.EPOCH);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres.remplacer(nouveau, perimee));
    }

    @Test
    void doitPrendrePourReferenceLeProduitDuMemeMetsAuMemeRepas() {
        // Arrange
        RecetteId poulet = ProductionFabrique.recette();
        List<Production> duJour = journee(poulet);

        // Act
        Optional<Quantite> reference = DepassementProduction.reference(duJour, Optional.of(diner), poulet);

        // Assert
        assertThat(reference).contains(quantite("62"));
    }

    @Test
    void doitPrendrePourReferenceLeProduitDuMetsSurLaJourneeSansRepas() {
        // Arrange
        RecetteId poulet = ProductionFabrique.recette();
        List<Production> duJour = journee(poulet);

        // Act
        Optional<Quantite> reference = DepassementProduction.reference(duJour, Optional.empty(), poulet);

        // Assert
        assertThat(reference).contains(quantite("92"));
    }

    @Test
    void doitNAvoirAucuneReferenceSansProduitDuMets() {
        // Arrange
        List<Production> duJour = journee(ProductionFabrique.recette());

        // Act
        Optional<Quantite> reference = DepassementProduction.reference(duJour, Optional.of(diner), ProductionFabrique.recette());

        // Assert
        assertThat(reference).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(value = {"63, 62, true", "62, 62, false", "500, NULL, false"}, nullValues = "NULL")
    void doitSignalerUnePerteQuiDepasseLaReference(String perdue, String reference, boolean attendu) {
        // Arrange
        Optional<Quantite> produite = Optional.ofNullable(reference).map(ProductionFabrique::quantite);

        // Act
        boolean depasse = DepassementProduction.depasse(quantite(perdue), produite);

        // Assert
        assertThat(depasse).isEqualTo(attendu);
    }

    @Test
    void doitPorterLesCodesDesRefusDuModule() {
        // Act
        List<ExceptionMetier> refus = List.of(new SiteIntrouvable(), new PerteIntrouvable(), new PerteDejaCorrigee());

        // Assert
        assertThat(refus).extracting(ExceptionMetier::code)
                .containsExactly("production.site.introuvable", "production.perte.introuvable", "production.perte.deja-corrigee");
        assertThat(refus).hasExactlyElementsOfTypes(SiteIntrouvable.class, PerteIntrouvable.class, PerteDejaCorrigee.class);
        assertThat(refus.get(1)).isInstanceOf(RessourceIntrouvable.class);
        assertThat(refus.get(2)).isInstanceOf(ConflitMetier.class);
    }

    @Test
    void doitPublierDesEvenementsEnTypesDuJdk() {
        // Arrange
        UUID id = UUID.randomUUID();
        LocalDate jour = JOUR;

        // Act
        List<EvenementDomaine> evenements = List.of(new ProductionEnregistree(locataire, id,
                        new ProductionEnregistree.Repas(site.valeur(), jour, diner.valeur()), id, BigDecimal.TEN, Optional.of(BigDecimal.ONE)),
                new SurplusDisponible(locataire, id, site.valeur(), id, BigDecimal.TEN, jour.plusDays(2)),
                new PerteEnregistree(locataire, id, new PerteEnregistree.Lieu(site.valeur(), jour),
                        new PerteEnregistree.Objet("METS", id, BigDecimal.ONE, Optional.empty()),
                        new PerteEnregistree.Classement(id, id, Optional.of(BigDecimal.ONE)), Optional.of(id)));

        // Assert
        assertThat(evenements).extracting(EvenementDomaine::locataire).containsOnly(locataire);
        assertThat(((ProductionEnregistree) evenements.get(0)).portionsPrecedentes()).contains(BigDecimal.ONE);
        assertThat(((SurplusDisponible) evenements.get(1)).utiliserAuPlusTard()).isEqualTo(jour.plusDays(2));
        assertThat(((PerteEnregistree) evenements.get(2)).corrige()).contains(id);
        assertThat(new ProductionId(id).valeur()).isEqualTo(id);
    }

    private List<Production> journee(RecetteId poulet) {
        return List.of(
                ProductionFabrique.production(locataire, repas, poulet, quantites("60", "62", null)),
                ProductionFabrique.production(locataire, ProductionFabrique.repas(site, ProductionFabrique.typeRepas()), poulet,
                        quantites("40", "30", null)),
                ProductionFabrique.production(locataire, repas, ProductionFabrique.recette(), quantites("10", "10", null)),
                ProductionFabrique.production(locataire, ProductionFabrique.repas(site, ProductionFabrique.typeRepas()), poulet,
                        quantites("5", null, null)));
    }
}
