package ca.vinaitsolution.vinafoodservice.catalogue.application;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.AjouterArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.CreerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirConversionsCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirConversionsCommande.ConversionSaisie;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande.NutrimentSaisi;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.DefinirValeursNutritivesCommande.PortionSaisie;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.ModifierDenreeCommande.AllergeneSaisi;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerArticleCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.RetirerDenreeCommande;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.AjouterArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.CreerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirConversionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.DefinirValeursNutritivesGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.EditionDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.ModifierDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerArticleGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.RetirerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleAjouteVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeRetiree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.BaseNutritive;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CategorieId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.CodeDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.NomDenree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Commandes du catalogue sur doublures (VF-02, EF-29, EF-30) : validations ensemble, catalogues désignés, portée, verrou. */
class CommandesCatalogueTest {

    private static final VersionAgregat V0 = VersionAgregat.INITIALE;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DenreeRepositoryMemoire memoire = new DenreeRepositoryMemoire();
    private final ReferencesFixes references = new ReferencesFixes();
    private final HorlogeReglable horloge = new HorlogeReglable(CatalogueFabrique.INSTANT);
    private final EditionDenreeGestionnaire.Services services = new EditionDenreeGestionnaire.Services(memoire, references,
            permission -> true, horloge);
    private final EditionDenreeGestionnaire.Services fermes = new EditionDenreeGestionnaire.Services(memoire, references,
            permission -> false, horloge);
    private final CreerDenreeGestionnaire creation = new CreerDenreeGestionnaire(services, UUID::randomUUID);
    private final ModifierDenreeGestionnaire modification = new ModifierDenreeGestionnaire(services);
    private final DefinirValeursNutritivesGestionnaire valeurs = new DefinirValeursNutritivesGestionnaire(services);
    private final DefinirConversionsGestionnaire conversions = new DefinirConversionsGestionnaire(services);
    private final AjouterArticleGestionnaire ajout = new AjouterArticleGestionnaire(services, UUID::randomUUID, references);
    private final RetirerArticleGestionnaire retraitArticle = new RetirerArticleGestionnaire(services);
    private final RetirerDenreeGestionnaire retrait = new RetirerDenreeGestionnaire(services);

    @Test
    void doitCreerUneDenreeActiveALaVersionInitiale() {
        // Act
        DenreeId id = creation.traiter(creer("pro-0001", Optional.of(ReferencesFixes.VIANDES.id()), Optional.of(ReferencesFixes.KG.id())));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(d -> d.contenu().fiche().code(), d -> d.revision().version(),
                d -> d.identite().unitePrincipale(), d -> d.revision().auteur())
                .containsExactly(new CodeDenree("PRO-0001"), V0, new UniteId(ReferencesFixes.KG.id()), Optional.of(CatalogueFabrique.AUTEUR));
    }

    @Test
    void doitRendreToutesLesErreursDeCreationEnsemble() {
        // Arrange
        CreerDenreeCommande commande = new CreerDenreeCommande(locataire, "-", "x", Optional.of(ReferencesFixes.CATEGORIE_RETIREE.id()),
                Optional.of(ReferencesFixes.UNITE_RETIREE.id()), CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("code", "nom", "categorieId", "unitePrincipaleId");
    }

    @Test
    void doitExigerUneCategorieEtUneUnitePrincipale() {
        // Arrange
        CreerDenreeCommande commande = creer("PRO-0001", Optional.empty(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("categorieId", "catalogue.denree.categorie-inconnue"),
                        new ErreurChamp("unitePrincipaleId", "catalogue.denree.unite-inconnue"));
    }

    @Test
    void doitRefuserUnCodeDejaUtilise() {
        // Arrange
        poulet();
        CreerDenreeCommande doublon = creer("PRO-0001", Optional.of(ReferencesFixes.VIANDES.id()), Optional.of(ReferencesFixes.KG.id()));

        // Act & Assert
        assertThatExceptionOfType(CodeDenreeDejaUtilise.class).isThrownBy(() -> creation.traiter(doublon));
    }

    @Test
    void doitFermerLaCreationHorsPortee() {
        // Arrange
        CreerDenreeGestionnaire horsPortee = new CreerDenreeGestionnaire(fermes, UUID::randomUUID);

        // Act & Assert
        assertThatExceptionOfType(CatalogueHorsPortee.class).isThrownBy(() -> horsPortee.traiter(creer("PRO-0001", Optional.empty(),
                Optional.empty())));
    }

    @Test
    void doitModifierLaFicheEtSesAllergenes() {
        // Arrange
        DenreeId poulet = poulet();
        ModifierDenreeCommande.Saisie saisie = new ModifierDenreeCommande.Saisie("PRO-0002", "Poulet entier",
                Optional.of(ReferencesFixes.VIANDES.id()), List.of(allergene(ReferencesFixes.LAIT.id(), "CONTIENT"),
                allergene(ReferencesFixes.OEUFS.id(), "TRACES")));

        // Act
        VersionAgregat version = modification.traiter(new ModifierDenreeCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet)).get().extracting(d -> d.contenu().fiche().allergenes(), d -> d.revision().version())
                .containsExactly(Map.of(new AllergeneId(ReferencesFixes.LAIT.id()), PresenceAllergene.CONTIENT,
                        new AllergeneId(ReferencesFixes.OEUFS.id()), PresenceAllergene.TRACES), version);
    }

    @Test
    void doitAdmettreLaCategorieEtLAllergeneRetiresDejaCitesParLaDenree() {
        // Arrange
        DenreeId ancienne = ancienne();
        ModifierDenreeCommande.Saisie saisie = new ModifierDenreeCommande.Saisie("EPI-0001", "Cannelle",
                Optional.of(ReferencesFixes.CATEGORIE_RETIREE.id()), List.of(allergene(ReferencesFixes.ALLERGENE_RETIRE.id(), "TRACES")));

        // Act
        VersionAgregat version = modification.traiter(new ModifierDenreeCommande(locataire, ancienne, saisie, V0, CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserUneNouvelleCategorieRetireeEtDesAllergenesFautifs() {
        // Arrange
        DenreeId poulet = poulet();
        ModifierDenreeCommande.Saisie saisie = new ModifierDenreeCommande.Saisie("PRO-0001", "Poulet",
                Optional.of(ReferencesFixes.CATEGORIE_RETIREE.id()), List.of(allergene(ReferencesFixes.ALLERGENE_RETIRE.id(), "CONTIENT"),
                new AllergeneSaisi(Optional.empty(), "CONTIENT"), allergene(ReferencesFixes.LAIT.id(), "CONTIENT"),
                allergene(ReferencesFixes.LAIT.id(), "TRACES"), allergene(ReferencesFixes.OEUFS.id(), "PEUT")));
        ModifierDenreeCommande commande = new ModifierDenreeCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("categorieId", "catalogue.denree.categorie-inconnue"),
                        new ErreurChamp("allergenes", "catalogue.allergene.en-double"),
                        new ErreurChamp("allergenes", "catalogue.allergene.inconnu"),
                        new ErreurChamp("allergenes", "catalogue.allergene.presence-invalide"));
    }

    @Test
    void doitRefuserUneModificationPartieDUneVersionDepassee() {
        // Arrange
        DenreeId poulet = poulet();
        ModifierDenreeCommande commande = new ModifierDenreeCommande(locataire, poulet, fichePoulet(), new VersionAgregat(4),
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitRendreIntrouvableUneDenreeInconnue() {
        // Arrange
        ModifierDenreeCommande commande = new ModifierDenreeCommande(locataire, new DenreeId(UUID.randomUUID()), fichePoulet(), V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(DenreeIntrouvable.class).isThrownBy(() -> modification.traiter(commande));
    }

    @Test
    void doitFermerLaModificationHorsPortee() {
        // Arrange
        ModifierDenreeCommande commande = new ModifierDenreeCommande(locataire, poulet(), fichePoulet(), V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(CatalogueHorsPortee.class).isThrownBy(() -> new ModifierDenreeGestionnaire(fermes).traiter(commande));
    }

    @Test
    void doitDefinirDesValeursParPortionAvecLeurSource() {
        // Arrange
        DenreeId poulet = poulet();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("PORTION",
                Optional.of(new PortionSaisie(new BigDecimal("250"), Optional.of(ReferencesFixes.LITRE.id()))), Optional.of(" FCEN "),
                List.of(new NutrimentSaisi("ENERGIE", new BigDecimal("120")), new NutrimentSaisi("SODIUM", new BigDecimal("75.5"))));

        // Act
        valeurs.traiter(new DefinirValeursNutritivesCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet).orElseThrow().contenu().valeursNutritives()).get()
                .extracting(v -> v.portion().map(Quantite::valeur), v -> v.source().map(s -> s.valeur()), v -> v.quantites().size())
                .containsExactly(Optional.of(new BigDecimal("250")), Optional.of("FCEN"), 2);
    }

    @Test
    void doitIgnorerUneSourceVidePourUneBaseDeCentGrammes() {
        // Arrange
        DenreeId poulet = poulet();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("CENT_GRAMMES", Optional.empty(),
                Optional.of("  "), List.of());

        // Act
        valeurs.traiter(new DefinirValeursNutritivesCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet).orElseThrow().contenu().valeursNutritives()).get()
                .extracting(ValeursNutritives::base, ValeursNutritives::source).containsExactly(BaseNutritive.CENT_GRAMMES, Optional.empty());
    }

    @Test
    void doitRendreLesErreursDesValeursNutritivesEnsemble() {
        // Arrange
        DenreeId poulet = poulet();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("PAR_TASSE",
                Optional.of(new PortionSaisie(BigDecimal.ONE, Optional.of(ReferencesFixes.UNITE_RETIREE.id()))),
                Optional.of("s".repeat(201)), List.of(new NutrimentSaisi("VITAMINE_Z", BigDecimal.ONE),
                new NutrimentSaisi("FER", BigDecimal.ONE), new NutrimentSaisi("FER", BigDecimal.TEN)));
        DefinirValeursNutritivesCommande commande = new DefinirValeursNutritivesCommande(locataire, poulet, saisie, V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> valeurs.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("base", "catalogue.nutrition.base-invalide"),
                        new ErreurChamp("portionUniteId", "catalogue.nutrition.unite-inconnue"),
                        new ErreurChamp("source", "catalogue.nutrition.source-invalide"),
                        new ErreurChamp("nutriments", "catalogue.nutrition.nutriment-en-double"),
                        new ErreurChamp("nutriments", "catalogue.nutrition.nutriment-inconnu"));
    }

    @Test
    void doitExigerLaTailleDeLaPortion() {
        // Arrange
        DenreeId poulet = poulet();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("PORTION",
                Optional.of(new PortionSaisie(null, Optional.of(ReferencesFixes.LITRE.id()))), Optional.empty(), List.of());
        DefinirValeursNutritivesCommande commande = new DefinirValeursNutritivesCommande(locataire, poulet, saisie, V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> valeurs.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portion", ValeursNutritives.PORTION_REQUISE));
    }

    @Test
    void doitRefuserUneQuantiteDeNutrimentHorsBornes() {
        // Arrange
        DenreeId poulet = poulet();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("CENT_GRAMMES", Optional.empty(),
                Optional.empty(), List.of(new NutrimentSaisi("SODIUM", new BigDecimal("-1"))));
        DefinirValeursNutritivesCommande commande = new DefinirValeursNutritivesCommande(locataire, poulet, saisie, V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> valeurs.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("nutriments", ValeursNutritives.QUANTITE_INVALIDE));
    }

    @Test
    void doitAdmettreLUniteDePortionRetireeDejaDeclaree() {
        // Arrange
        DenreeId ancienne = ancienne();
        DefinirValeursNutritivesCommande.Saisie saisie = new DefinirValeursNutritivesCommande.Saisie("PORTION",
                Optional.of(new PortionSaisie(BigDecimal.TEN, Optional.of(ReferencesFixes.UNITE_RETIREE.id()))), Optional.empty(),
                List.of());

        // Act
        VersionAgregat version = valeurs.traiter(new DefinirValeursNutritivesCommande(locataire, ancienne, saisie, V0,
                CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRemplacerLesConversions() {
        // Arrange
        DenreeId poulet = poulet();

        // Act
        conversions.traiter(new DefinirConversionsCommande(locataire, poulet, List.of(conversion(ReferencesFixes.CAISSE.id(), "18")), V0,
                CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet).orElseThrow().contenu().conversions())
                .isEqualTo(Map.of(new UniteId(ReferencesFixes.CAISSE.id()), new FacteurConversion(new BigDecimal("18"))));
    }

    @Test
    void doitAdmettreLUniteRetireeDejaConvertie() {
        // Arrange
        DenreeId ancienne = ancienne();

        // Act
        VersionAgregat version = conversions.traiter(new DefinirConversionsCommande(locataire, ancienne,
                List.of(conversion(ReferencesFixes.UNITE_RETIREE.id(), "3.785")), V0, CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRendreUneErreurParMotifDeConversion() {
        // Arrange
        DenreeId poulet = poulet();
        List<ConversionSaisie> saisies = List.of(conversion(ReferencesFixes.UNITE_RETIREE.id(), "1"),
                new ConversionSaisie(Optional.empty(), BigDecimal.ONE), conversion(ReferencesFixes.CAISSE.id(), "18"),
                conversion(ReferencesFixes.CAISSE.id(), "20"), conversion(ReferencesFixes.LITRE.id(), "0"));
        DefinirConversionsCommande commande = new DefinirConversionsCommande(locataire, poulet, saisies, V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> conversions.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("conversions", "catalogue.conversion.en-double"),
                        new ErreurChamp("conversions", "catalogue.conversion.facteur-invalide"),
                        new ErreurChamp("conversions", "catalogue.conversion.unite-inconnue"));
    }

    @Test
    void doitRefuserTropDeConversionsAvantDeChargerLaDenree() {
        // Arrange
        List<ConversionSaisie> saisies = IntStream.rangeClosed(0, Denree.CONVERSIONS_MAX)
                .mapToObj(i -> new ConversionSaisie(Optional.of(UUID.randomUUID()), BigDecimal.ONE)).toList();
        DefinirConversionsCommande commande = new DefinirConversionsCommande(locataire, new DenreeId(UUID.randomUUID()), saisies, V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> conversions.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("conversions", Denree.CONVERSIONS_TROP_NOMBREUSES));
    }

    @Test
    void doitAjouterUnArticleEtRendreSonIdentifiantEtLaNouvelleVersion() {
        // Arrange
        DenreeId poulet = poulet();

        // Act
        ArticleAjouteVue ajoute = ajout.traiter(new AjouterArticleCommande(locataire, poulet, article("DN-44120"), V0,
                CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet).orElseThrow().contenu().articles())
                .extracting(a -> a.id().valeur(), a -> a.conditionnement().facteur().valeur(), a -> ajoute.version())
                .containsExactly(tuple(ajoute.id(), new BigDecimal("18"), 1L));
    }

    @Test
    void doitRendreToutesLesErreursDeLArticleEnsemble() {
        // Arrange
        DenreeId poulet = poulet();
        AjouterArticleCommande.Saisie saisie = new AjouterArticleCommande.Saisie(Optional.of(UUID.randomUUID()), "#", " ",
                Optional.of(ReferencesFixes.UNITE_RETIREE.id()), BigDecimal.ZERO);
        AjouterArticleCommande commande = new AjouterArticleCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ajout.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly("fournisseurId", "codeProduit", "format", "uniteCommandeId", "facteur");
    }

    @Test
    void doitExigerUnFournisseurEtUneUniteDeCommande() {
        // Arrange
        DenreeId poulet = poulet();
        AjouterArticleCommande.Saisie saisie = new AjouterArticleCommande.Saisie(Optional.empty(), "DN-1", "Caisse", Optional.empty(),
                BigDecimal.ONE);
        AjouterArticleCommande commande = new AjouterArticleCommande(locataire, poulet, saisie, V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ajout.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fournisseurId", "catalogue.article.fournisseur-inconnu"),
                        new ErreurChamp("uniteCommandeId", "catalogue.article.unite-inconnue"));
    }

    @Test
    void doitRefuserUnProduitDuFournisseurDejaReferenceDansLeTenant() {
        // Arrange
        DenreeId poulet = poulet();
        ajout.traiter(new AjouterArticleCommande(locataire, poulet, article("DN-44120"), V0, CatalogueFabrique.AUTEUR));
        DenreeId lait = creation.traiter(creer("LAI-0002", Optional.of(ReferencesFixes.VIANDES.id()), Optional.of(ReferencesFixes.LITRE.id())));
        AjouterArticleCommande doublon = new AjouterArticleCommande(locataire, lait, article("DN-44120"), V0, CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ArticleDejaReference.class).isThrownBy(() -> ajout.traiter(doublon));
    }

    @Test
    void doitRetirerUnArticle() {
        // Arrange
        DenreeId poulet = poulet();
        ArticleAjouteVue ajoute = ajout.traiter(new AjouterArticleCommande(locataire, poulet, article("DN-44120"), V0,
                CatalogueFabrique.AUTEUR));

        // Act
        retraitArticle.traiter(new RetirerArticleCommande(locataire, poulet, new ArticleId(ajoute.id()), new VersionAgregat(1),
                CatalogueFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, poulet).orElseThrow().contenu().articles()).extracting(a -> a.estActif())
                .containsExactly(false);
    }

    @Test
    void doitRefuserDeRetirerUnArticleInconnu() {
        // Arrange
        RetirerArticleCommande commande = new RetirerArticleCommande(locataire, poulet(), new ArticleId(UUID.randomUUID()), V0,
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ArticleIntrouvable.class).isThrownBy(() -> retraitArticle.traiter(commande));
    }

    @Test
    void doitRetirerLaDenreeEtRefuserEnsuiteSaModification() {
        // Arrange
        DenreeId poulet = poulet();
        retrait.traiter(new RetirerDenreeCommande(locataire, poulet, V0, CatalogueFabrique.AUTEUR));
        ModifierDenreeCommande commande = new ModifierDenreeCommande(locataire, poulet, fichePoulet(), new VersionAgregat(1),
                CatalogueFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(DenreeRetiree.class).isThrownBy(() -> modification.traiter(commande));
    }

    private DenreeId poulet() {
        return creation.traiter(creer("PRO-0001", Optional.of(ReferencesFixes.VIANDES.id()), Optional.of(ReferencesFixes.KG.id())));
    }

    /** Denrée enregistrée avant le retrait de sa catégorie, de son allergène et de l'unité de sa portion et de sa conversion. */
    private DenreeId ancienne() {
        UniteId retiree = new UniteId(ReferencesFixes.UNITE_RETIREE.id());
        Denree.Fiche fiche = new Denree.Fiche(new CodeDenree("EPI-0001"), new NomDenree("Cannelle"),
                new CategorieId(ReferencesFixes.CATEGORIE_RETIREE.id()),
                Map.of(new AllergeneId(ReferencesFixes.ALLERGENE_RETIRE.id()), PresenceAllergene.TRACES));
        Denree denree = new Denree(new Denree.Identite(new DenreeId(UUID.randomUUID()), locataire, new UniteId(ReferencesFixes.KG.id())),
                new Denree.Contenu(fiche, true, Optional.of(new ValeursNutritives(BaseNutritive.PORTION,
                        Optional.of(new Quantite(BigDecimal.ONE, retiree)), Map.of(Nutriment.ENERGIE, BigDecimal.ONE), Optional.empty())),
                        Map.of(retiree, new FacteurConversion(new BigDecimal("3.785"))), List.of()),
                Revision.initiale(CatalogueFabrique.AUTEUR, CatalogueFabrique.INSTANT));
        memoire.ajouter(denree);
        return denree.id();
    }

    private CreerDenreeCommande creer(String code, Optional<UUID> categorie, Optional<UUID> unite) {
        return new CreerDenreeCommande(locataire, code, "Poitrine de poulet", categorie, unite, CatalogueFabrique.AUTEUR);
    }

    private static ModifierDenreeCommande.Saisie fichePoulet() {
        return new ModifierDenreeCommande.Saisie("PRO-0001", "Poulet", Optional.of(ReferencesFixes.VIANDES.id()), List.of());
    }

    private static AllergeneSaisi allergene(UUID id, String presence) {
        return new AllergeneSaisi(Optional.of(id), presence);
    }

    private static ConversionSaisie conversion(UUID unite, String facteur) {
        return new ConversionSaisie(Optional.of(unite), new BigDecimal(facteur));
    }

    private static AjouterArticleCommande.Saisie article(String code) {
        return new AjouterArticleCommande.Saisie(Optional.of(ReferencesFixes.DISTRIBUTEUR.id()), code, "Caisse de 4 × 4,5 kg",
                Optional.of(ReferencesFixes.CAISSE.id()), new BigDecimal("18.000"));
    }
}
