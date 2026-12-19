package ca.vinaitsolution.vinafoodservice.traiteur.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.JournalDemandeComplet;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.MAINTENANT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.RESIDENT;
import static ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique.texte;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Machine à états de la demande de traiteur et paramètres du tenant (VF-30, EF-57). */
class EntitesTraiteurTest {

    private static final Instant PLUS_TARD = MAINTENANT.plusSeconds(3600);

    @Test
    void doitDeposerUneDemandeNeuveSoumise() {
        // Arrange
        DemandeTraiteur.Identite identite = TraiteurFabrique.identite(new LocataireId(UUID.randomUUID()), new SiteId(UUID.randomUUID()));

        // Act
        DemandeTraiteur demande = DemandeTraiteur.deposer(identite, TraiteurFabrique.besoin(), MAINTENANT);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(demande.estNeuve()).isTrue();
        assertThat(demande.identite()).isEqualTo(identite);
        assertThat(demande.acceptation()).isEmpty();
        assertThat(demande.etapesNouvelles()).containsExactly(new Etape(EtatDemandeTraiteur.SOUMISE, RESIDENT, MAINTENANT,
                Optional.empty()));
        assertThat(demande.rangPremiereNouvelle()).isZero();
        assertThat(demande.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(demande.versionSuivante()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(demande.estDemandeePar(RESIDENT)).isTrue();
        assertThat(demande.estDemandeePar(CHEF)).isFalse();
    }

    @Test
    void doitReprendreUneDemandeChargeeSansEtapeNouvelle() {
        // Arrange
        DemandeTraiteur deposee = TraiteurFabrique.demande();

        // Act
        DemandeTraiteur chargee = recharger(deposee, new VersionAgregat(3));

        // Assert
        assertThat(chargee.estNeuve()).isFalse();
        assertThat(chargee.etapesNouvelles()).isEmpty();
        assertThat(chargee.rangPremiereNouvelle()).isEqualTo(1);
        assertThat(chargee.versionSuivante()).isEqualTo(new VersionAgregat(4));
    }

    @Test
    void doitRevenirALExamenApresUneModification() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande();
        demande.demanderPrecision(texte("Combien de végétariens ?"), CHEF, MAINTENANT);
        Besoin nouveau = TraiteurFabrique.besoin();

        // Act
        demande.modifier(nouveau, PLUS_TARD);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.SOUMISE);
        assertThat(demande.besoin()).isEqualTo(nouveau);
        assertThat(demande.message()).isEmpty();
        assertThat(demande.etapes()).extracting(Etape::etat).containsExactly(EtatDemandeTraiteur.SOUMISE,
                EtatDemandeTraiteur.PRECISION_DEMANDEE, EtatDemandeTraiteur.SOUMISE);
    }

    @Test
    void doitAccepterAvecUnePropositionEtUnMessage() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande();
        DemandeTraiteur.Acceptation acceptation = TraiteurFabrique.acceptation();

        // Act
        demande.accepter(acceptation, CHEF, PLUS_TARD, Optional.of(texte("Avec plaisir")));

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.ACCEPTEE);
        assertThat(demande.acceptation()).contains(acceptation);
        assertThat(demande.message()).contains(texte("Avec plaisir"));
        assertThat(demande.etapes().getLast().par()).isEqualTo(CHEF);
    }

    @Test
    void doitRefuserAvecUnMotifUneDemandeEnAttenteDePrecision() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande();
        demande.demanderPrecision(texte("Quel lieu ?"), CHEF, MAINTENANT);

        // Act
        demande.refuser(texte("Sans réponse"), CHEF, PLUS_TARD);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.REFUSEE);
        assertThat(demande.message()).contains(texte("Sans réponse"));
    }

    @Test
    void doitAnnulerUneDemandeAcceptee() {
        // Arrange
        DemandeTraiteur demande = TraiteurFabrique.demande();
        demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());

        // Act
        demande.annuler(PLUS_TARD);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.ANNULEE);
        assertThat(demande.etapes().getLast().par()).isEqualTo(RESIDENT);
    }

    @Test
    void doitServirEnPubliantLesArticlesDeLaProposition() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SiteId site = new SiteId(UUID.randomUUID());
        DemandeTraiteur demande = TraiteurFabrique.demande(locataire, site);
        UUID recette = UUID.randomUUID();
        UUID lait = UUID.randomUUID();
        UUID litre = UUID.randomUUID();
        demande.accepter(TraiteurFabrique.acceptation(TraiteurFabrique.mets(recette, "12"), TraiteurFabrique.denree(lait, "2.5", litre)),
                CHEF, MAINTENANT, Optional.empty());

        // Act
        DemandeTraiteurServie servie = demande.servir(CHEF, PLUS_TARD);

        // Assert
        assertThat(demande.etat()).isEqualTo(EtatDemandeTraiteur.SERVIE);
        assertThat(servie).isEqualTo(new DemandeTraiteurServie(locataire, demande.identite().id().valeur(), site.valeur(), List.of(
                new DemandeTraiteurServie.ArticleServi(0, "METS", recette, new BigDecimal("12"), Optional.empty()),
                new DemandeTraiteurServie.ArticleServi(1, "DENREE", lait, new BigDecimal("2.5"), Optional.of(litre))),
                new DemandeTraiteurServie.Service(CHEF.sujet(), PLUS_TARD)));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = {"ACCEPTEE", "REFUSEE", "SERVIE", "ANNULEE"})
    void doitRefuserDeModifierUneDemandeDecidee(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.modifier(TraiteurFabrique.besoin(), PLUS_TARD));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = {"REFUSEE", "SERVIE", "ANNULEE"})
    void doitRefuserDAnnulerUneDemandeClose(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.annuler(PLUS_TARD));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = "SOUMISE", mode = EnumSource.Mode.EXCLUDE)
    void doitNAccepterQuUneDemandeSoumise(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);
        DemandeTraiteur.Acceptation acceptation = TraiteurFabrique.acceptation();

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.accepter(acceptation, CHEF, PLUS_TARD,
                Optional.empty()));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = "SOUMISE", mode = EnumSource.Mode.EXCLUDE)
    void doitNeDemanderUnePrecisionQueSurUneDemandeSoumise(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.demanderPrecision(texte("Quoi ?"), CHEF, PLUS_TARD));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = {"ACCEPTEE", "REFUSEE", "SERVIE", "ANNULEE"})
    void doitRefuserDeRefuserUneDemandeDecidee(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.refuser(texte("Non"), CHEF, PLUS_TARD));
    }

    @ParameterizedTest
    @EnumSource(value = EtatDemandeTraiteur.class, names = "ACCEPTEE", mode = EnumSource.Mode.EXCLUDE)
    void doitNeServirQuUneDemandeAcceptee(EtatDemandeTraiteur etat) {
        // Arrange
        DemandeTraiteur demande = dans(etat);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> demande.servir(CHEF, PLUS_TARD));
    }

    @Test
    void doitBornerLeJournalACinquanteEtapes() {
        // Arrange
        DemandeTraiteur deposee = TraiteurFabrique.demande();
        List<Etape> journal = Collections.nCopies(DemandeTraiteur.ETAPES_MAX, new Etape(EtatDemandeTraiteur.SOUMISE, RESIDENT, MAINTENANT,
                Optional.empty()));
        DemandeTraiteur pleine = new DemandeTraiteur(deposee.identite(), deposee.besoin(), new DemandeTraiteur.Etat(
                EtatDemandeTraiteur.SOUMISE, Optional.empty(), Optional.empty(), journal, VersionAgregat.INITIALE));

        // Act & Assert
        assertThatExceptionOfType(JournalDemandeComplet.class).isThrownBy(() -> pleine.annuler(PLUS_TARD))
                .extracting(JournalDemandeComplet::code).isEqualTo("traiteur.demande.journal-complet");
    }

    @Test
    void doitExigerUnJournalQuiFinitSurLEtatCourant() {
        // Arrange
        List<Etape> journal = List.of(new Etape(EtatDemandeTraiteur.SOUMISE, RESIDENT, MAINTENANT, Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.ACCEPTEE,
                Optional.empty(), Optional.empty(), journal, VersionAgregat.INITIALE));
    }

    @Test
    void doitExigerUnJournalNonVide() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.SOUMISE,
                Optional.empty(), Optional.empty(), List.of(), VersionAgregat.INITIALE));
    }

    @Test
    void doitRefuserDesElementsNuls() {
        // Arrange
        DemandeTraiteur d = TraiteurFabrique.demande();
        DemandeTraiteur.Identite i = d.identite();
        List<Etape> journal = d.etapes();
        DemandeTraiteur.Etat etat = new DemandeTraiteur.Etat(EtatDemandeTraiteur.SOUMISE, Optional.empty(), Optional.empty(), journal, VersionAgregat.INITIALE);
        List<Runnable> constructions = List.of(
                () -> new DemandeTraiteur.Identite(null, i.locataire(), i.site(), RESIDENT),
                () -> new DemandeTraiteur.Identite(i.id(), null, i.site(), RESIDENT),
                () -> new DemandeTraiteur.Identite(i.id(), i.locataire(), null, RESIDENT),
                () -> new DemandeTraiteur.Identite(i.id(), i.locataire(), i.site(), null),
                () -> new DemandeTraiteur.Acceptation(null, TraiteurFabrique.acceptation().cout()),
                () -> new DemandeTraiteur.Acceptation(TraiteurFabrique.acceptation().proposition(), null),
                () -> new DemandeTraiteur.Etat(null, Optional.empty(), Optional.empty(), journal, VersionAgregat.INITIALE),
                () -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.SOUMISE, null, Optional.empty(), journal, VersionAgregat.INITIALE),
                () -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.SOUMISE, Optional.empty(), Optional.empty(), journal, null),
                () -> new DemandeTraiteur.Etat(EtatDemandeTraiteur.SOUMISE, Optional.empty(), null, journal, VersionAgregat.INITIALE),
                () -> d.definirAvis(null),
                () -> new DemandeTraiteur(null, d.besoin(), etat),
                () -> new DemandeTraiteur(i, null, etat),
                () -> d.modifier(null, PLUS_TARD),
                () -> d.accepter(null, CHEF, PLUS_TARD, Optional.empty()));

        // Act
        long refus = constructions.stream().filter(EntitesTraiteurTest::echoueSurNul).count();

        // Assert
        assertThat(refus).isEqualTo(15);
    }

    @Test
    void doitProposerLeDelaiParDefautAvantToutParametrage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresTraiteur parametres = ParametresTraiteur.parDefaut(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.delai()).isEqualTo(new DelaiMinimal(72));
        assertThat(parametres.estAvisCourrielActif()).isFalse();
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRemplacerLeDelaiSurLaVersionLue() {
        // Arrange
        ParametresTraiteur parametres = ParametresTraiteur.parDefaut(new LocataireId(UUID.randomUUID()));

        // Act
        parametres.remplacer(new ParametresTraiteur.Reglages(new DelaiMinimal(48), true), new Modification(VersionAgregat.INITIALE,
                CHEF, MAINTENANT));

        // Assert
        assertThat(parametres.delai()).isEqualTo(new DelaiMinimal(48));
        assertThat(parametres.estAvisCourrielActif()).isTrue();
        assertThat(parametres.reglages()).isEqualTo(new ParametresTraiteur.Reglages(new DelaiMinimal(48), true));
        assertThat(parametres.revision()).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(CHEF), MAINTENANT));
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionPerimee() {
        // Arrange
        ParametresTraiteur parametres = ParametresTraiteur.parDefaut(new LocataireId(UUID.randomUUID()));
        Modification perimee = new Modification(new VersionAgregat(4), CHEF, MAINTENANT);
        ParametresTraiteur.Reglages reglages = new ParametresTraiteur.Reglages(new DelaiMinimal(48), false);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres.remplacer(reglages, perimee));
    }

    @Test
    void doitRefuserDesParametresIncomplets() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Revision revision = new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH);
        ParametresTraiteur.Reglages reglages = new ParametresTraiteur.Reglages(new DelaiMinimal(1), false);
        List<Runnable> constructions = List.of(
                () -> new ParametresTraiteur(null, reglages, revision),
                () -> new ParametresTraiteur(locataire, null, revision),
                () -> new ParametresTraiteur(locataire, reglages, null),
                () -> new ParametresTraiteur.Reglages(null, false),
                () -> new ParametresTraiteur(locataire, reglages, revision).remplacer(null, new Modification(VersionAgregat.INITIALE, CHEF,
                        MAINTENANT)));

        // Act
        long refus = constructions.stream().filter(EntitesTraiteurTest::echoueSurNul).count();

        // Assert
        assertThat(refus).isEqualTo(5);
    }

    private static DemandeTraiteur recharger(DemandeTraiteur demande, VersionAgregat version) {
        return new DemandeTraiteur(demande.identite(), demande.besoin(), new DemandeTraiteur.Etat(demande.etat(), demande.acceptation(),
                demande.avis(), demande.etapes(), version));
    }

    private static DemandeTraiteur dans(EtatDemandeTraiteur etat) {
        DemandeTraiteur demande = TraiteurFabrique.demande();
        switch (etat) {
            case SOUMISE -> { }
            case PRECISION_DEMANDEE -> demande.demanderPrecision(texte("Quoi ?"), CHEF, MAINTENANT);
            case ACCEPTEE -> demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
            case REFUSEE -> demande.refuser(texte("Non"), CHEF, MAINTENANT);
            case SERVIE -> {
                demande.accepter(TraiteurFabrique.acceptation(), CHEF, MAINTENANT, Optional.empty());
                demande.servir(CHEF, MAINTENANT);
            }
            case ANNULEE -> demande.annuler(MAINTENANT);
        }
        return demande;
    }

    private static boolean echoueSurNul(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException refus) {
            return true;
        }
    }

}
