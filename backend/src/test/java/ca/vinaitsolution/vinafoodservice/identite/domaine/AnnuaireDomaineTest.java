package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AnnuaireIndisponible;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeEnrolementInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeSecondFacteurInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.DefiInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.RoleIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueRolesParGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.politique.PolitiqueSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.RechercheCompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CorrespondanceGroupeId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomDistinctif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.CompteAnnuaireMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Annuaire de l'organisme, comptes d'annuaire, rôles par groupe et exigence du second facteur (VM-06, ADR 0045). */
class AnnuaireDomaineTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final Instant MAINTENANT = Instant.parse("2026-11-27T15:00:00Z");

    private static PlageReseauInterne interne(String notation) {
        return new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), TENANT, PlageReseau.lire(notation), "Établissement");
    }

    @Test
    void doitNeConnecterPersonneTantQueLAnnuaireNEstPasConfigure() {
        // Act
        ParametresAnnuaire initiaux = ParametresAnnuaire.initiaux(TENANT);

        // Assert
        assertThat(initiaux.active()).isEmpty();
        assertThat(initiaux.estActif()).isFalse();
        assertThat(initiaux.configuration()).isEmpty();
        assertThat(initiaux.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(initiaux.locataire()).isEqualTo(TENANT);
        assertThat(new ParametresAnnuaire(TENANT, true, Optional.empty(), initiaux.revision()).estActif()).isFalse();
    }

    @Test
    void doitConfigurerEtActiverSurLaVersionLue() {
        // Act
        ParametresAnnuaire actif = AnnuaireFabrique.actif(TENANT);

        // Assert
        assertThat(actif.active()).isPresent();
        assertThat(actif.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(actif.revision().auteur()).contains(new Acteur("admin-acces"));
    }

    @Test
    void doitGarderLaConfigurationSansLUtiliserQuandLAnnuaireEstInactif() {
        // Arrange
        ParametresAnnuaire parametres = AnnuaireFabrique.actif(TENANT);

        // Act
        parametres.configurer(parametres.configuration().orElseThrow(), false,
                new Modification(new VersionAgregat(1), new Acteur("admin-acces"), MAINTENANT));

        // Assert
        assertThat(parametres.active()).isEmpty();
        assertThat(parametres.configuration()).isPresent();
    }

    @Test
    void doitRefuserUneConfigurationPrepareeSurUneAutreVersion() {
        // Arrange
        ParametresAnnuaire parametres = AnnuaireFabrique.actif(TENANT);
        ParametresAnnuaire.Configuration configuration = parametres.configuration().orElseThrow();
        Modification perimee = new Modification(VersionAgregat.INITIALE, new Acteur("autre"), MAINTENANT);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres.configurer(configuration, true, perimee));
    }

    @Test
    void doitImposerUnDelaiProgressifAuCompteDAnnuaireAuDelaDeCinqEchecs() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, "jtremblay");
        CompteAnnuaire compte = CompteAnnuaire.ouvrir(utilisateur);
        Stream.generate(() -> MAINTENANT).limit(4).forEach(compte::enregistrerEchec);

        // Act
        compte.enregistrerEchec(MAINTENANT);

        // Assert
        assertThat(compte.estEnAttente(MAINTENANT)).isTrue();
        assertThat(compte.estEnAttente(MAINTENANT.plusSeconds(1))).isFalse();
        assertThat(compte.etat().echecs()).isEqualTo(5);
        assertThat(compte.locataire()).isEqualTo(TENANT);
        assertThat(compte.utilisateur()).isEqualTo(utilisateur.id());
    }

    @Test
    void doitRemettreLesEchecsAZeroEtRevoquerLesSessions() {
        // Arrange
        CompteAnnuaire compte = CompteAnnuaire.ouvrir(IdentiteFabrique.utilisateur(TENANT, "jtremblay"));
        compte.enregistrerEchec(MAINTENANT);
        compte.enregistrerSucces(MAINTENANT);

        // Act
        compte.revoquerSessions();

        // Assert
        assertThat(compte.etat()).isEqualTo(new CompteAnnuaire.Etat(1, 0, Optional.empty(), Optional.of(MAINTENANT)));
    }

    @Test
    void doitRefuserDesCompteursNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CompteAnnuaire.Etat(-1, 0, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRefuserDesEchecsNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CompteAnnuaire.Etat(0, -1, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitDonnerLesRolesDesSeulsGroupesPresents() {
        // Arrange
        RoleId pharmacien = new RoleId(UUID.randomUUID());
        RoleId infirmiere = new RoleId(UUID.randomUUID());
        List<CorrespondanceGroupe> correspondances = List.of(
                new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), TENANT,
                        new NomDistinctif("CN=Pharmaciens,OU=Groupes,DC=exemple"), pharmacien),
                new CorrespondanceGroupe(new CorrespondanceGroupeId(UUID.randomUUID()), TENANT,
                        new NomDistinctif("cn=infirmieres,ou=groupes,dc=exemple"), infirmiere));

        // Act
        Set<RoleId> roles = PolitiqueRolesParGroupe.roles(correspondances, Set.of(new NomDistinctif("cn=pharmaciens, ou=groupes, dc=exemple")));

        // Assert
        assertThat(roles).containsExactly(pharmacien);
        assertThat(PolitiqueRolesParGroupe.roles(correspondances, Set.of())).isEmpty();
    }

    @ParameterizedTest(name = "{0} → second facteur exigé : {1}")
    @CsvSource({"10.20.1.5, false", "203.0.113.7, true", "2001:db8::1, true"})
    void doitExigerLeSecondFacteurHorsDesPlagesInternes(String adresse, boolean attendu) {
        // Act
        boolean exige = PolitiqueSecondFacteur.estExige(AdresseReseau.lire(adresse), List.of(interne("10.20.0.0/16"),
                interne("192.168.0.0/16")));

        // Assert
        assertThat(exige).isEqualTo(attendu);
    }

    @Test
    void doitExigerLeSecondFacteurSansPlageDeclareeOuSansAdresseLisible() {
        // Act
        boolean sansPlage = PolitiqueSecondFacteur.estExige(AdresseReseau.lire("10.20.1.5"), List.of());

        // Assert
        assertThat(sansPlage).isTrue();
        assertThat(PolitiqueSecondFacteur.estExige(Optional.empty(), List.of(interne("10.0.0.0/8")))).isTrue();
    }

    @Test
    void doitValiderLeLibelleDUnePlageInterne() {
        // Act
        PlageReseauInterne plage = new PlageReseauInterne(new PlageReseauId(UUID.randomUUID()), TENANT, PlageReseau.lire("10.0.0.0/8"),
                "  Siège  ");

        // Assert
        assertThat(plage.libelle()).isEqualTo("Siège");
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseauInterne.libelle(" "));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseauInterne.libelle("x".repeat(101)));
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> PlageReseauInterne.libelle(null));
    }

    @Test
    void doitRetrouverLeCompteDAnnuaireDUnUtilisateurActifSeulementSiLAnnuaireEstActif() {
        // Arrange
        AnnuaireMemoire annuaire = new AnnuaireMemoire();
        IdentiteMemoire identite = new IdentiteMemoire();
        CompteAnnuaireMemoire comptes = new CompteAnnuaireMemoire();
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(TENANT, "jtremblay");
        identite.ajouter(utilisateur);
        comptes.enregistrer(CompteAnnuaire.ouvrir(utilisateur));
        RechercheCompteAnnuaire recherche = new RechercheCompteAnnuaire(annuaire, identite, comptes);
        Optional<CompteAnnuaire> inactif = recherche.rechercher(TENANT, new SujetUtilisateur("jtremblay"));
        annuaire.enregistrer(AnnuaireFabrique.actif(TENANT), VersionAgregat.INITIALE);

        // Act
        Optional<CompteAnnuaire> trouve = recherche.rechercher(TENANT, new SujetUtilisateur("jtremblay"));

        // Assert
        assertThat(inactif).isEmpty();
        assertThat(trouve).isPresent();
        assertThat(recherche.rechercher(TENANT, new SujetUtilisateur("inconnu"))).isEmpty();
    }

    @Test
    void doitPorterUnCodeStablePourChaqueRefus() {
        // Arrange
        List<Supplier<ExceptionMetier>> refus = List.of(AnnuaireIndisponible::new, EnrolementRequis::new, CodeSecondFacteurInvalide::new,
                DefiInvalide::new, CodeEnrolementInvalide::new, SecondFacteurDejaActif::new, EnrolementIntrouvable::new,
                SecondFacteurIntrouvable::new, CorrespondanceExistante::new, CorrespondanceIntrouvable::new, PlageExistante::new,
                PlageIntrouvable::new, RoleIntrouvable::new);

        // Act
        List<String> codes = refus.stream().map(Supplier::get).map(ExceptionMetier::code).toList();

        // Assert
        assertThat(codes).hasSize(13).allMatch(code -> code.startsWith("identite."))
                .contains("identite.annuaire.indisponible", "identite.second-facteur.enrolement-requis");
        assertThat(Set.copyOf(codes)).hasSize(12);
        assertThat(new AnnuaireIndisponible().secondesAvantReprise()).isEqualTo(Duration.ofSeconds(30).toSeconds());
    }
}
