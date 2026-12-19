package ca.vinaitsolution.vinafoodservice.traiteur.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ArticleSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeciderDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.EstimerCoutRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.BancTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Examen d'une demande par le chef : décision, estimation du coût et service (VF-30, EF-57). */
class DecisionTraiteurTest {

    private final BancTraiteur banc = new BancTraiteur();

    @Test
    void doitAccepterAvecLaPropositionEtSonCoutEstime() {
        // Arrange
        DemandeId id = deposee(banc.residence);
        DeciderDemandeCommande commande = decision(id, "ACCEPTER", " Avec plaisir ", List.of(mets("18"), denree("2.5")));

        // Act
        banc.decider().traiter(commande);

        // Assert
        DemandeTraiteur acceptee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        assertThat(acceptee.etat()).isEqualTo(EtatDemandeTraiteur.ACCEPTEE);
        assertThat(acceptee.message()).contains(new TexteBorne("Avec plaisir"));
        assertThat(acceptee.acceptation().orElseThrow().cout()).isEqualTo(new CoutEstime(new BigDecimal("21.60"), true));
        assertThat(acceptee.acceptation().orElseThrow().proposition().articles()).extracting(article -> article.nom())
                .containsExactly("Pouding", "Lait");
    }

    @Test
    void doitRefuserAvecUnMotif() {
        // Arrange
        DemandeId id = deposee(banc.residence);

        // Act
        banc.decider().traiter(decision(id, "REFUSER", "Cuisine fermée ce jour-là", List.of()));

        // Assert
        DemandeTraiteur refusee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        assertThat(refusee.etat()).isEqualTo(EtatDemandeTraiteur.REFUSEE);
        assertThat(refusee.message()).contains(new TexteBorne("Cuisine fermée ce jour-là"));
    }

    @Test
    void doitDemanderUnePrecision() {
        // Arrange
        DemandeId id = deposee(banc.residence);

        // Act
        banc.decider().traiter(decision(id, "DEMANDER_PRECISION", "Combien de végétariens ?", List.of()));

        // Assert
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().etat()).isEqualTo(EtatDemandeTraiteur.PRECISION_DEMANDEE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"REFUSER", "DEMANDER_PRECISION"})
    void doitExigerUnMessagePourRefuserOuDemanderUnePrecision(String decision) {
        // Arrange
        DeciderDemandeCommande commande = decision(deposee(banc.residence), decision, "  ", List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.decider().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("message", "traiteur.decision.message-requis"));
    }

    @Test
    void doitRefuserUneDecisionInconnueEtUnMessageTropLong() {
        // Arrange
        DeciderDemandeCommande commande = decision(deposee(banc.residence), "ANNULER", "x".repeat(501), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.decider().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("decision", "traiteur.decision.inconnue"),
                        new ErreurChamp("message", "traiteur.decision.message-invalide"));
    }

    @Test
    void doitRefuserUnMotifTropLongSansLeDireAbsent() {
        // Arrange
        DeciderDemandeCommande commande = new DeciderDemandeCommande(banc.locataire, CHEF, deposee(banc.residence),
                new DeciderDemandeCommande.Saisie("REFUSER", "x".repeat(501), null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.decider().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("message", "traiteur.decision.message-invalide"));
    }

    @Test
    void doitExigerUnePropositionDeUnATrenteArticles() {
        // Arrange
        DemandeId id = deposee(banc.residence);
        List<DeciderDemandeCommande> commandes = List.of(decision(id, "ACCEPTER", null, List.of()),
                decision(id, "ACCEPTER", null, Collections.nCopies(31, mets("1"))));

        // Act
        List<List<ErreurChamp>> erreurs = commandes.stream().map(this::erreurs).toList();

        // Assert
        assertThat(erreurs).containsOnly(List.of(new ErreurChamp("proposition", "traiteur.decision.proposition-requise")));
    }

    @Test
    void doitSignalerChaqueArticleInvalideParSonRang() {
        // Arrange
        UUID inactive = banc.sources.inscrireDenree("Crème", false).id();
        DeciderDemandeCommande commande = decision(deposee(banc.residence), "ACCEPTER", null, List.of(
                new ArticleSaisiCommande("PLAT", banc.pouding, BigDecimal.ONE),
                new ArticleSaisiCommande("METS", UUID.randomUUID(), BigDecimal.ZERO),
                new ArticleSaisiCommande("DENREE", inactive, BigDecimal.ONE),
                new ArticleSaisiCommande("METS", null, null),
                mets("4")));

        // Act
        List<ErreurChamp> erreurs = erreurs(commande);

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("proposition[0].nature", "traiteur.proposition.nature-inconnue"),
                new ErreurChamp("proposition[1].quantite", "traiteur.proposition.quantite-invalide"),
                new ErreurChamp("proposition[1].objetId", "traiteur.proposition.objet-inconnu"),
                new ErreurChamp("proposition[2].objetId", "traiteur.proposition.objet-inconnu"),
                new ErreurChamp("proposition[3].quantite", "traiteur.proposition.quantite-invalide"),
                new ErreurChamp("proposition[3].objetId", "traiteur.proposition.objet-inconnu"));
    }

    @Test
    void doitTaireUneDemandeDUnSiteHorsDeLaPorteeDuChef() {
        // Arrange
        SiteId voisin = banc.sources.ouvrir("Résidence Sud");
        DemandeId id = deposee(voisin);
        banc.restreindre(PermissionTraiteur.EXAMINER.code(), banc.residence);
        DeciderDemandeCommande commande = decision(id, "REFUSER", "Non", List.of());

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.decider().traiter(commande));
    }

    @Test
    void doitServirLaDemandeAccepteeEtPublierSaSortieDInventaire() {
        // Arrange
        DemandeId id = deposee(banc.residence);
        banc.decider().traiter(decision(id, "ACCEPTER", null, List.of(mets("18"))));

        // Act
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));

        // Assert
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().etat()).isEqualTo(EtatDemandeTraiteur.SERVIE);
        assertThat(banc.publies).filteredOn(DemandeTraiteurServie.class::isInstance).singleElement()
                .isInstanceOfSatisfying(DemandeTraiteurServie.class, servie -> {
            assertThat(servie.siteId()).isEqualTo(banc.residence.valeur());
            assertThat(servie.articles()).singleElement().satisfies(article -> {
                assertThat(article.objetId()).isEqualTo(banc.pouding);
                assertThat(article.quantite()).isEqualByComparingTo("18");
            });
        });
    }

    @Test
    void doitTaireAuServiceUneDemandeHorsDeLaPortee() {
        // Arrange
        DemandeId id = deposee(banc.residence);
        banc.restreindre(PermissionTraiteur.EXAMINER.code());
        ServirDemandeCommande commande = new ServirDemandeCommande(banc.locataire, CHEF, id);

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.servir().traiter(commande));
    }

    @Test
    void doitEstimerLeCoutDUnePropositionSansRienEnregistrer() {
        // Arrange
        EstimerCoutRequete requete = new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                List.of(mets("10")));

        // Act
        CoutEstimeVue cout = banc.estimer().traiter(requete);

        // Assert
        assertThat(cout).isEqualTo(new CoutEstimeVue(Optional.of(new BigDecimal("12.00")), false));
    }

    @Test
    void doitMasquerLeMontantSansLaPermissionDeLireLesCouts() {
        // Arrange
        banc.restreindre(CoutsTraiteur.PERMISSION_LECTURE);
        EstimerCoutRequete requete = new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                List.of(mets("10")));

        // Act
        CoutEstimeVue cout = banc.estimer().traiter(requete);

        // Assert
        assertThat(cout).isEqualTo(new CoutEstimeVue(Optional.empty(), false));
    }

    @Test
    void doitRendreLesErreursDEstimation() {
        // Arrange
        EstimerCoutRequete requete = new EstimerCoutRequete(banc.locataire, Optional.empty(), Optional.empty(), null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.estimer().traiter(requete))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::code)
                .containsExactly("traiteur.demande.site-inconnu", "traiteur.demande.date-requise", "traiteur.decision.proposition-requise");
    }

    @Test
    void doitEstimerUnCoutPartielQuandUnMetsNEstPasChiffreOuLUnDeSesCoutsEstPartiel() {
        // Arrange
        UUID nonChiffre = banc.sources.inscrireMets("Tarte");
        UUID partiel = banc.sources.inscrireMets("Crêpes");
        banc.sources.couter(partiel, "0.50", true);
        List<EstimerCoutRequete> requetes = List.of(
                new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                        List.of(new ArticleSaisiCommande("METS", nonChiffre, BigDecimal.TEN))),
                new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                        List.of(new ArticleSaisiCommande("METS", partiel, BigDecimal.TEN))),
                new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                        List.of(new ArticleSaisiCommande("METS", nonChiffre, BigDecimal.TEN), mets("10"))));

        // Act
        List<CoutEstimeVue> couts = requetes.stream().map(requete -> banc.estimer().traiter(requete)).toList();

        // Assert
        assertThat(couts).containsExactly(new CoutEstimeVue(Optional.of(new BigDecimal("0.00")), true),
                new CoutEstimeVue(Optional.of(new BigDecimal("5.00")), true), new CoutEstimeVue(Optional.of(new BigDecimal("12.00")), true));
    }

    @Test
    void doitNeRienDemanderAuxCoutsPourUnePropositionSansMets() {
        // Arrange
        EstimerCoutRequete requete = new EstimerCoutRequete(banc.locataire, Optional.of(banc.residence.valeur()), Optional.of(JOUR),
                List.of(denree("1")));

        // Act
        CoutEstimeVue cout = banc.estimer().traiter(requete);

        // Assert
        assertThat(cout.estPartiel()).isTrue();
        assertThat(banc.sources.recettesChiffrees).isEmpty();
    }

    private DemandeId deposee(SiteId site) {
        DemandeTraiteur demande = TraiteurFabrique.demande(banc.locataire, site);
        banc.demandes.enregistrer(demande);
        return demande.identite().id();
    }

    private DeciderDemandeCommande decision(DemandeId id, String decision, String message, List<ArticleSaisiCommande> articles) {
        return new DeciderDemandeCommande(banc.locataire, CHEF, id, new DeciderDemandeCommande.Saisie(decision, message, articles));
    }

    private ArticleSaisiCommande mets(String portions) {
        return new ArticleSaisiCommande("METS", banc.pouding, new BigDecimal(portions));
    }

    private ArticleSaisiCommande denree(String quantite) {
        return new ArticleSaisiCommande("DENREE", banc.lait, new BigDecimal(quantite));
    }

    private List<ErreurChamp> erreurs(DeciderDemandeCommande commande) {
        try {
            banc.decider().traiter(commande);
            return List.of();
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
    }
}
