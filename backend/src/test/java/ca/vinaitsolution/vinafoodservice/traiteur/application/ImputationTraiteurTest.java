package ca.vinaitsolution.vinafoodservice.traiteur.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerImputationTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandeRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.LireImputationTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.BancTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Imputation des services de traiteur servis (VF-48, ADR 0176) : chiffrage au service sur les sorties d'inventaire et le forfait du
 * type, consigné une fois, publié selon la catégorie ; lecture du coût sur la demande ; paramètres d'imputation du tenant.
 */
class ImputationTraiteurTest {

    private final BancTraiteur banc = new BancTraiteur();

    @Test
    void doitChiffrerLeServiceSurSesSortiesEtLeForfaitDuTypeEtPublierSonImputation() {
        // Arrange
        imputer("ENGAGEMENT", forfait(banc.buffet, "2.50"));
        DemandeId id = acceptee();
        banc.sorties.put(id, new BigDecimal("41.255"));

        // Act
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));

        // Assert
        assertThat(banc.publies.getLast()).isEqualTo(new ServiceTraiteurChiffre(banc.locataire, id.valeur(), banc.residence.valeur(),
                new ServiceTraiteurChiffre.Imputation("ENGAGEMENT", new BigDecimal("71.26"), reference(id), MAINTENANT)));
        assertThat(banc.publies).filteredOn(DemandeTraiteurServie.class::isInstance).hasSize(1);
        assertThat(banc.unites).hasValue(1);
    }

    @Test
    void doitConsignerLeCoutSansRienPublierQuandLeTenantNImputePas() {
        // Arrange
        imputer("AUCUNE", forfait(banc.buffet, "5"));
        DemandeId id = acceptee();

        // Act
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));

        // Assert
        assertThat(banc.publies).noneMatch(ServiceTraiteurChiffre.class::isInstance);
        assertThat(banc.imputations.du(banc.locataire, id)).map(CoutServiceVue::categorie).contains("AUCUNE");
    }

    @Test
    void doitNePublierQuUneImputationParServiceMemeChiffreDeuxFois() {
        // Arrange
        DemandeId id = acceptee();
        banc.sorties.put(id, new BigDecimal("10"));
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));
        DemandeTraiteur servie = banc.demandes.charger(banc.locataire, id).orElseThrow();

        // Act
        Optional<ServiceTraiteurChiffre> rejoue = banc.chiffrage().chiffrer(servie, MAINTENANT.plusSeconds(5));

        // Assert
        assertThat(rejoue).isEmpty();
        assertThat(banc.publies).filteredOn(ServiceTraiteurChiffre.class::isInstance).singleElement()
                .extracting(evenement -> ((ServiceTraiteurChiffre) evenement).imputation().categorie()).isEqualTo("CONSOMMATION");
    }

    @Test
    void doitMontrerLeCoutDuServiceSurLaDemandeServie() {
        // Arrange
        imputer("CONSOMMATION", forfait(banc.buffet, "1"));
        DemandeId id = acceptee();
        banc.sorties.put(id, new BigDecimal("3"));
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));

        // Act
        CoutServiceVue cout = banc.demande().traiter(new DemandeRequete(banc.locataire, id)).service().orElseThrow();

        // Assert
        assertThat(cout).isEqualTo(new CoutServiceVue(reference(id), "CONSOMMATION", MAINTENANT, Optional.of(new CoutServiceVue.Montants(
                new BigDecimal("3.00"), new BigDecimal("1.00"), 12, new BigDecimal("15.00")))));
    }

    @Test
    void doitMasquerLesMontantsDuCoutSansLaLectureDesCoutsDuSite() {
        // Arrange
        DemandeId id = acceptee();
        banc.servir().traiter(new ServirDemandeCommande(banc.locataire, CHEF, id));
        banc.restreindre(CoutsTraiteur.PERMISSION_LECTURE);

        // Act
        CoutServiceVue cout = banc.demande().traiter(new DemandeRequete(banc.locataire, id)).service().orElseThrow();

        // Assert
        assertThat(cout.reference()).isEqualTo(reference(id));
        assertThat(cout.montants()).isEmpty();
    }

    @Test
    void doitNeMontrerAucunCoutAvantLeService() {
        // Arrange
        DemandeId id = acceptee();

        // Act
        Optional<CoutServiceVue> cout = banc.demande().traiter(new DemandeRequete(banc.locataire, id)).service();

        // Assert
        assertThat(cout).isEmpty();
    }

    @Test
    void doitRendreLesParametresParDefautAUnTenantQuiNEnAPas() {
        // Arrange
        LireImputationTraiteurRequete requete = new LireImputationTraiteurRequete(banc.locataire);

        // Act
        ImputationTraiteurVue vue = banc.lireImputation().traiter(requete);

        // Assert
        assertThat(vue).isEqualTo(new ImputationTraiteurVue("CONSOMMATION", List.of(), 0));
    }

    @Test
    void doitRemplacerCategorieEtForfaitsSurLaVersionLue() {
        // Arrange
        RemplacerImputationTraiteurCommande commande = commande(VersionAgregat.INITIALE, "ENGAGEMENT",
                List.of(forfait(banc.buffet, "12.5")));

        // Act
        ImputationTraiteurVue remplacee = banc.parametrerImputation().traiter(commande);

        // Assert
        ImputationTraiteurVue attendue = new ImputationTraiteurVue("ENGAGEMENT", List.of(new ImputationTraiteurVue.Forfait(banc.buffet,
                new BigDecimal("12.50"))), 1);
        assertThat(remplacee).isEqualTo(attendue);
        assertThat(banc.lireImputation().traiter(new LireImputationTraiteurRequete(banc.locataire))).isEqualTo(attendue);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        imputer("CONSOMMATION");
        RemplacerImputationTraiteurCommande tardive = commande(VersionAgregat.INITIALE, "AUCUNE", List.of());

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> banc.parametrerImputation().traiter(tardive));
    }

    @Test
    void doitRendreToutesLesErreursDeSaisieEnsembleParChamp() {
        // Arrange
        UUID retire = banc.sources.designer(ReferencesTraiteur.ROLE_TYPES, "COCKTAIL", false);
        List<RemplacerImputationTraiteurCommande.Forfait> forfaits = List.of(forfait(banc.buffet, "1"), forfait(banc.buffet, "1"),
                forfait(retire, "1"), new RemplacerImputationTraiteurCommande.Forfait(null, null), forfait(banc.buffet, "1000.01"),
                forfait(UUID.randomUUID(), "0.001"));

        // Act
        List<ErreurChamp> erreurs = erreurs(commande(VersionAgregat.INITIALE, "FACTURE", forfaits));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("categorie", "traiteur.imputation.categorie-invalide"),
                new ErreurChamp("forfaits[1].typeTraiteurId", "traiteur.imputation.type-en-double"),
                new ErreurChamp("forfaits[2].typeTraiteurId", "traiteur.imputation.type-inconnu"),
                new ErreurChamp("forfaits[3].typeTraiteurId", "traiteur.imputation.type-inconnu"),
                new ErreurChamp("forfaits[3].montantParPersonne", "traiteur.imputation.forfait-invalide"),
                new ErreurChamp("forfaits[4].typeTraiteurId", "traiteur.imputation.type-en-double"),
                new ErreurChamp("forfaits[4].montantParPersonne", "traiteur.imputation.forfait-invalide"),
                new ErreurChamp("forfaits[5].typeTraiteurId", "traiteur.imputation.type-inconnu"),
                new ErreurChamp("forfaits[5].montantParPersonne", "traiteur.imputation.forfait-invalide"));
    }

    @Test
    void doitRefuserPlusDeCinquanteForfaits() {
        // Arrange
        List<RemplacerImputationTraiteurCommande.Forfait> forfaits = Collections.nCopies(51, forfait(banc.buffet, "1"));

        // Act
        List<ErreurChamp> erreurs = erreurs(commande(VersionAgregat.INITIALE, "CONSOMMATION", forfaits));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("forfaits", "traiteur.imputation.forfaits-trop-nombreux"));
    }

    @Test
    void doitTenirUneSaisieSansForfaitsPourAucunForfait() {
        // Arrange
        RemplacerImputationTraiteurCommande.Saisie saisie = new RemplacerImputationTraiteurCommande.Saisie("AUCUNE", null);

        // Act
        ImputationTraiteurVue vue = banc.parametrerImputation().traiter(new RemplacerImputationTraiteurCommande(banc.locataire,
                VersionAgregat.INITIALE, saisie, CHEF));

        // Assert
        assertThat(vue.forfaits()).isEmpty();
        assertThat(vue.categorie()).isEqualTo("AUCUNE");
    }

    private DemandeId acceptee() {
        DemandeTraiteur demande = DemandeTraiteur.deposer(TraiteurFabrique.identite(banc.locataire, banc.residence),
                TraiteurFabrique.besoin(new TypeTraiteurId(banc.buffet)), MAINTENANT);
        demande.accepter(TraiteurFabrique.acceptation(TraiteurFabrique.mets(banc.pouding, "12")), CHEF, MAINTENANT, Optional.empty());
        banc.demandes.enregistrer(demande);
        return demande.identite().id();
    }

    private void imputer(String categorie, RemplacerImputationTraiteurCommande.Forfait... forfaits) {
        banc.parametrerImputation().traiter(commande(VersionAgregat.INITIALE, categorie, List.of(forfaits)));
    }

    private RemplacerImputationTraiteurCommande commande(VersionAgregat version, String categorie,
                                                         List<RemplacerImputationTraiteurCommande.Forfait> forfaits) {
        return new RemplacerImputationTraiteurCommande(banc.locataire, version, new RemplacerImputationTraiteurCommande.Saisie(categorie,
                forfaits), CHEF);
    }

    private static RemplacerImputationTraiteurCommande.Forfait forfait(UUID type, String montant) {
        return new RemplacerImputationTraiteurCommande.Forfait(type, new BigDecimal(montant));
    }

    private static String reference(DemandeId id) {
        return "TRAITEUR-" + id.valeur().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private List<ErreurChamp> erreurs(RemplacerImputationTraiteurCommande commande) {
        try {
            banc.parametrerImputation().traiter(commande);
            return List.of();
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
    }
}
