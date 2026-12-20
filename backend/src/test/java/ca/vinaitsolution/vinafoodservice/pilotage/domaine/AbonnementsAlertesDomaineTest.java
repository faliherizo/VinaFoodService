package ca.vinaitsolution.vinafoodservice.pilotage.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.AvisAlerteIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RoleAbonneIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerteId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureAbonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Domaine des abonnements et des avis d'alertes (VF-50, ADR 0178) : abonné, cibles, couverture d'une alerte, avis et son lien. */
class AbonnementsAlertesDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID CAMP = UUID.randomUUID();
    private static final UUID CAFETERIA = UUID.randomUUID();
    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final Abonne CHEF = Abonne.utilisateur(new Acteur("chef"));

    @Test
    void doitDesignerUnePersonneParSonSujet() {
        // Act
        Abonne personne = Abonne.utilisateur(new Acteur("chef"));

        // Assert
        assertThat(personne).isEqualTo(new Abonne(NatureAbonne.UTILISATEUR, "chef"));
        assertThat(personne.estRole()).isFalse();
    }

    @Test
    void doitDesignerUnRoleParSonIdentifiant() {
        // Arrange
        UUID role = UUID.randomUUID();

        // Act
        Abonne parRole = Abonne.role(role);

        // Assert
        assertThat(parRole.estRole()).isTrue();
        assertThat(parRole.role()).isEqualTo(role);
    }

    @Test
    void doitRefuserLeRoleDUnePersonne() {
        // Arrange
        Abonne personne = Abonne.utilisateur(new Acteur("chef"));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(personne::role);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void doitRefuserUnAbonneSansReference(String reference) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Abonne(NatureAbonne.UTILISATEUR, reference));
    }

    @Test
    void doitRefuserUneReferenceTropLongue() {
        // Arrange
        String longue = "s".repeat(Abonne.REFERENCE_MAX + 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Abonne(NatureAbonne.UTILISATEUR, longue));
    }

    @Test
    void doitAdmettreUneReferenceALaLongueurMaximale() {
        // Act
        Abonne abonne = new Abonne(NatureAbonne.UTILISATEUR, "s".repeat(Abonne.REFERENCE_MAX));

        // Assert
        assertThat(abonne.reference()).hasSize(Abonne.REFERENCE_MAX);
    }

    @Test
    void doitRefuserUnRoleQuiNEstPasUnIdentifiant() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Abonne(NatureAbonne.ROLE, "gerant"));
    }

    @ParameterizedTest
    @CsvSource({"DATE_LIMITE, CAMP, true", "DATE_LIMITE, CAFETERIA, false", "SURPLUS, CAMP, false"})
    void doitCouvrirLesAlertesDuTypeAuSiteNomme(TypeAlerte type, String site, boolean couverte) {
        // Arrange
        CibleAbonnement auCamp = new CibleAbonnement(Optional.of(CAMP), TypeAlerte.DATE_LIMITE);

        // Act
        boolean couvre = auCamp.couvre(alerte(type, "CAMP".equals(site) ? CAMP : CAFETERIA));

        // Assert
        assertThat(couvre).isEqualTo(couverte);
        assertThat(auCamp.estTousLesSites()).isFalse();
    }

    @Test
    void doitCouvrirLesAlertesDuTypeATousLesSites() {
        // Arrange
        CibleAbonnement partout = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);

        // Act
        boolean couvre = partout.couvre(alerte(TypeAlerte.SURPLUS, CAFETERIA));

        // Assert
        assertThat(couvre).isTrue();
        assertThat(partout.estTousLesSites()).isTrue();
    }

    @Test
    void doitDireSiLAbonnementCouvreUneAlerteEtOrdonnerSesCibles() {
        // Arrange
        CibleAbonnement surplus = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);
        CibleAbonnement dateAuCamp = new CibleAbonnement(Optional.of(CAMP), TypeAlerte.DATE_LIMITE);
        CibleAbonnement datePartout = new CibleAbonnement(Optional.empty(), TypeAlerte.DATE_LIMITE);

        // Act
        AbonnementAlertes abonnement = new AbonnementAlertes(LOCATAIRE, Abonne.utilisateur(new Acteur("chef")),
                List.of(surplus, dateAuCamp, datePartout));

        // Assert
        assertThat(abonnement.cibles()).containsExactly(datePartout, dateAuCamp, surplus);
        assertThat(abonnement.couvre(alerte(TypeAlerte.SURPLUS, CAFETERIA))).isTrue();
        assertThat(abonnement.couvre(alerte(TypeAlerte.ECART, CAMP))).isFalse();
        assertThat(abonnement.estVide()).isFalse();
        assertThat(abonnement.locataire()).isEqualTo(LOCATAIRE);
        assertThat(abonnement.abonne().reference()).isEqualTo("chef");
    }

    @Test
    void doitNeRienCouvrirSansCible() {
        // Act
        AbonnementAlertes aucun = AbonnementAlertes.aucun(LOCATAIRE, Abonne.role(UUID.randomUUID()));

        // Assert
        assertThat(aucun.estVide()).isTrue();
        assertThat(aucun.couvre(alerte(TypeAlerte.SURPLUS, CAMP))).isFalse();
    }

    @Test
    void doitRefuserUneCibleEnDouble() {
        // Arrange
        CibleAbonnement cible = new CibleAbonnement(Optional.empty(), TypeAlerte.SURPLUS);
        List<CibleAbonnement> doublon = List.of(cible, cible);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new AbonnementAlertes(LOCATAIRE, CHEF, doublon));
    }

    @Test
    void doitRefuserPlusDeCinquanteCibles() {
        // Arrange
        List<CibleAbonnement> trop = cibles(AbonnementAlertes.CIBLES_MAX + 1);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new AbonnementAlertes(LOCATAIRE, CHEF, trop)).withMessageContaining("50");
    }

    @Test
    void doitAdmettreCinquanteCibles() {
        // Act
        AbonnementAlertes abonnement = new AbonnementAlertes(LOCATAIRE, CHEF, cibles(AbonnementAlertes.CIBLES_MAX));

        // Assert
        assertThat(abonnement.cibles()).hasSize(AbonnementAlertes.CIBLES_MAX);
    }

    @Test
    void doitEmettreUnAvisNonLuQuiMeneALaListeFiltreeSansRienDeLAlerte() {
        // Arrange
        UUID id = UUID.randomUUID();
        Alerte alerte = alerte(TypeAlerte.DATE_LIMITE, CAMP);

        // Act
        AvisAlerte avis = AvisAlerte.emettre(id, "chef", alerte, LE);

        // Assert
        assertThat(avis.id()).isEqualTo(id);
        assertThat(avis.destinataire()).isEqualTo("chef");
        assertThat(avis.objet()).isEqualTo(new AvisAlerte.Objet(alerte.cle(), TypeAlerte.DATE_LIMITE, CAMP));
        assertThat(avis.emisLe()).isEqualTo(LE);
        assertThat(avis.estLu()).isFalse();
        assertThat(avis.lien()).isEqualTo("/alertes?site=" + CAMP + "&type=DATE_LIMITE");
    }

    @Test
    void doitDaterLaLectureDUnAvis() {
        // Arrange
        AvisAlerte avis = AvisAlerte.emettre(UUID.randomUUID(), "chef", alerte(TypeAlerte.SURPLUS, CAMP), LE);

        // Act
        AvisAlerte lu = avis.lu(LE.plusSeconds(60));

        // Assert
        assertThat(lu.estLu()).isTrue();
        assertThat(lu.luLe()).contains(LE.plusSeconds(60));
    }

    @Test
    void doitGarderLaPremiereLectureDUnAvis() {
        // Arrange
        AvisAlerte lu = AvisAlerte.emettre(UUID.randomUUID(), "chef", alerte(TypeAlerte.SURPLUS, CAMP), LE).lu(LE.plusSeconds(60));

        // Act
        AvisAlerte relu = lu.lu(LE.plusSeconds(120));

        // Assert
        assertThat(relu).isSameAs(lu);
    }

    @Test
    void doitRefuserUnIdentifiantDAvisNul() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AvisAlerteId(null));
    }

    @Test
    void doitRendreIntrouvableUnAvisSousSonCode() {
        // Act
        String code = new AvisAlerteIntrouvable().code();

        // Assert
        assertThat(code).isEqualTo(AvisAlerteIntrouvable.CODE);
    }

    @Test
    void doitRendreIntrouvableUnRoleSousSonCode() {
        // Act
        String code = new RoleAbonneIntrouvable().code();

        // Assert
        assertThat(code).isEqualTo(RoleAbonneIntrouvable.CODE);
    }

    private static List<CibleAbonnement> cibles(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new CibleAbonnement(Optional.of(UUID.randomUUID()), TypeAlerte.SURPLUS)).toList();
    }

    private static Alerte alerte(TypeAlerte type, UUID site) {
        return new Alerte(new Alerte.Constat(type, GraviteAlerte.AVERTISSEMENT, "2026-12-06"), site,
                new Alerte.Objet(NatureObjetAlerte.LOT, UUID.randomUUID(), "Farine tout usage"), Optional.of(LocalDate.of(2026, 12, 6)),
                List.of());
    }
}
