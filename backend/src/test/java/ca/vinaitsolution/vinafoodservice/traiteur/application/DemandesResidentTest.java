package ca.vinaitsolution.vinafoodservice.traiteur.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AnnulerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.AvisSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.BesoinSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.DeposerDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ModifierDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.BancTraiteur;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.JOUR;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Dépôt, modification et annulation d'une demande de traiteur par le résident (VF-30, EF-57). */
class DemandesResidentTest {

    private static final AvisSaisiCommande SANS_AVIS = new AvisSaisiCommande(null, false);

    private final BancTraiteur banc = new BancTraiteur();

    @Test
    void doitDeposerUneDemandeSoumiseSurLeSiteDuResident() {
        // Arrange
        DeposerDemandeCommande commande = depot(Optional.of(banc.residence.valeur()), saisie(banc.buffet, JOUR, 12));

        // Act
        DemandeId id = banc.deposer().traiter(commande);

        // Assert
        DemandeTraiteur deposee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        assertThat(deposee.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(deposee.identite().site()).isEqualTo(banc.residence);
        assertThat(deposee.estDemandeePar(RESIDENT)).isTrue();
        assertThat(deposee.besoin().lieu()).isEqualTo(new TexteBorne("Salle commune"));
        assertThat(deposee.besoin().restrictions()).contains(new TexteBorne("Sans arachides"));
        assertThat(deposee.besoin().remarques()).isEmpty();
    }

    @Test
    void doitRendreToutesLesErreursDUneSaisieIncomplete() {
        // Arrange
        BesoinSaisiCommande saisie = new BesoinSaisiCommande(Optional.empty(), new BesoinSaisiCommande.Moment(Optional.empty(),
                Optional.empty()), null, new BesoinSaisiCommande.Textes(" ", "x".repeat(301), "y".repeat(501)));
        DeposerDemandeCommande commande = depot(Optional.empty(), saisie);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::code)
                .containsExactly("traiteur.demande.site-inconnu", "traiteur.demande.type-inconnu", "traiteur.demande.date-requise",
                        "traiteur.demande.heure-requise", "traiteur.demande.personnes-invalides", "traiteur.demande.lieu-invalide",
                        "traiteur.demande.restrictions-invalides", "traiteur.demande.remarques-invalides");
    }

    @Test
    void doitExigerLHeureDuService() {
        // Arrange
        BesoinSaisiCommande saisie = new BesoinSaisiCommande(Optional.of(banc.buffet), new BesoinSaisiCommande.Moment(Optional.of(JOUR),
                Optional.empty()), 4, new BesoinSaisiCommande.Textes("Salle", null, null));
        DeposerDemandeCommande commande = depot(Optional.of(banc.residence.valeur()), saisie);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("heure", "traiteur.demande.heure-requise"));
    }

    @Test
    void doitRefuserUnSiteFermeOuHorsDeLaPortee() {
        // Arrange
        SiteId ferme = banc.sources.fermer("Camp fermé");
        SiteId voisin = banc.sources.ouvrir("Résidence Sud");
        banc.restreindre(PermissionTraiteur.DEMANDER.code(), banc.residence, ferme);

        // Act
        long refus = java.util.stream.Stream.of(ferme, voisin).filter(site -> erreurs(depot(Optional.of(site.valeur()),
                saisie(banc.buffet, JOUR, 4))).contains(new ErreurChamp("siteId", "traiteur.demande.site-inconnu"))).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitRefuserUnTypeDeServiceRetireOuInconnu() {
        // Arrange
        UUID retire = banc.sources.designer(ReferencesTraiteur.ROLE_TYPES, "BRUNCH", false);

        // Act
        long refus = java.util.stream.Stream.of(retire, UUID.randomUUID()).filter(type -> erreurs(depot(Optional.of(
                banc.residence.valeur()), saisie(type, JOUR, 4))).contains(new ErreurChamp("typeTraiteurId",
                "traiteur.demande.type-inconnu"))).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitExigerLeDelaiMinimalParametreDansLeFuseauDuSite() {
        // Arrange
        ParametresTraiteur parametres = ParametresTraiteur.parDefaut(banc.locataire);
        parametres.remplacer(new ParametresTraiteur.Reglages(new DelaiMinimal(240), false), new Modification(VersionAgregat.INITIALE,
                CHEF, MAINTENANT));
        banc.demandes.enregistrer(parametres, VersionAgregat.INITIALE);
        DeposerDemandeCommande commande = depot(Optional.of(banc.residence.valeur()), saisie(banc.buffet, JOUR, 4));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("date", "traiteur.demande.delai-insuffisant"));
    }

    @Test
    void doitAppliquerLeDelaiParDefautDeSoixanteDouzeHeures() {
        // Arrange
        DeposerDemandeCommande commande = depot(Optional.of(banc.residence.valeur()), saisie(banc.buffet, LocalDate.of(2027, 3, 3), 4));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("date", "traiteur.demande.delai-insuffisant"));
    }

    @ParameterizedTest
    @MethodSource("textesInvalides")
    void doitSignalerLeSeulTexteInvalide(String lieu, String restrictions, String remarques, String champ) {
        // Arrange
        BesoinSaisiCommande saisie = new BesoinSaisiCommande(Optional.of(banc.buffet), new BesoinSaisiCommande.Moment(Optional.of(JOUR),
                Optional.of(LocalTime.NOON)), 4, new BesoinSaisiCommande.Textes(lieu, restrictions, remarques));
        DeposerDemandeCommande commande = depot(Optional.of(banc.residence.valeur()), saisie);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.deposer().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).extracting(ErreurChamp::champ)
                .containsExactly(champ);
    }

    @Test
    void doitModifierSaDemandeEnAttenteDePrecision() {
        // Arrange
        DemandeId id = deposee();
        DemandeTraiteur chargee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        chargee.demanderPrecision(new TexteBorne("Combien ?"), CHEF, MAINTENANT);
        banc.demandes.enregistrer(chargee);
        ModifierDemandeCommande commande = new ModifierDemandeCommande(banc.locataire, RESIDENT, id, saisie(banc.buffet, JOUR, 30),
                SANS_AVIS);

        // Act
        banc.modifier().traiter(commande);

        // Assert
        DemandeTraiteur modifiee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        assertThat(modifiee.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(modifiee.besoin().personnes()).isEqualTo(30);
    }

    @Test
    void doitTaireLaDemandeDAutrui() {
        // Arrange
        ModifierDemandeCommande commande = new ModifierDemandeCommande(banc.locataire, new Acteur("voisin"), deposee(),
                saisie(banc.buffet, JOUR, 30), SANS_AVIS);

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.modifier().traiter(commande));
    }

    @Test
    void doitRefuserDeModifierUneDemandeDejaDecideeAvantDeValiderLaSaisie() {
        // Arrange
        DemandeId id = deposee();
        DemandeTraiteur chargee = banc.demandes.charger(banc.locataire, id).orElseThrow();
        chargee.refuser(new TexteBorne("Complet"), CHEF, MAINTENANT);
        banc.demandes.enregistrer(chargee);
        ModifierDemandeCommande commande = new ModifierDemandeCommande(banc.locataire, RESIDENT, id, saisie(null, JOUR, 0), SANS_AVIS);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> banc.modifier().traiter(commande));
    }

    @Test
    void doitValiderLaModification() {
        // Arrange
        ModifierDemandeCommande commande = new ModifierDemandeCommande(banc.locataire, RESIDENT, deposee(), saisie(banc.buffet, JOUR, 0),
                SANS_AVIS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> banc.modifier().traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("personnes", "traiteur.demande.personnes-invalides"));
    }

    @Test
    void doitAnnulerSaDemande() {
        // Arrange
        DemandeId id = deposee();

        // Act
        banc.annuler().traiter(new AnnulerDemandeCommande(banc.locataire, RESIDENT, id));

        // Assert
        assertThat(banc.demandes.charger(banc.locataire, id).orElseThrow().etat()).isEqualTo(EtatDemandeTraiteur.ANNULEE);
    }

    @Test
    void doitTaireLaDemandeDAutruiALAnnulation() {
        // Arrange
        AnnulerDemandeCommande commande = new AnnulerDemandeCommande(banc.locataire, new Acteur("voisin"), deposee());

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.annuler().traiter(commande));
    }

    @Test
    void doitTaireUneDemandeInconnue() {
        // Arrange
        AnnulerDemandeCommande commande = new AnnulerDemandeCommande(banc.locataire, RESIDENT, new DemandeId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(DemandeIntrouvable.class).isThrownBy(() -> banc.annuler().traiter(commande));
    }

    static Stream<Arguments> textesInvalides() {
        return Stream.of(Arguments.of("", null, null, "lieu"), Arguments.of("Salle", "r".repeat(301), null, "restrictions"),
                Arguments.of("Salle", null, "m".repeat(501), "remarques"));
    }

    private DemandeId deposee() {
        return banc.deposer().traiter(depot(Optional.of(banc.residence.valeur()), saisie(banc.buffet, JOUR, 12)));
    }

    private DeposerDemandeCommande depot(Optional<UUID> site, BesoinSaisiCommande saisie) {
        return new DeposerDemandeCommande(banc.locataire, RESIDENT, site, saisie, SANS_AVIS);
    }

    private static BesoinSaisiCommande saisie(UUID type, LocalDate jour, Integer personnes) {
        return new BesoinSaisiCommande(Optional.ofNullable(type), new BesoinSaisiCommande.Moment(Optional.of(jour),
                Optional.of(LocalTime.NOON)), personnes, new BesoinSaisiCommande.Textes(" Salle commune ", "Sans arachides", null));
    }

    private java.util.List<ErreurChamp> erreurs(DeposerDemandeCommande commande) {
        try {
            banc.deposer().traiter(commande);
            return java.util.List.of();
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
    }
}
