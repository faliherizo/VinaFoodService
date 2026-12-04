package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresContrats;
import ca.vinaitsolution.vinafoodservice.tarification.application.critere.CriteresListesPrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireContratRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireListePrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireParametresTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireReferencesTarificationRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireResumeQuarantaineRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerContratsRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerLignesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.ListerListesPrixRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireContratGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireParametresTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireReferencesTarificationGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.LireResumeQuarantaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerContratsGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerLignesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire.ListerListesPrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ParametresTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferencesTarificationVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ParametresTarificationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Lectures de la tarification sous le périmètre d'un fournisseur et d'un chef de site (VF-03b, ADR 0139). Le contrat d'essai dessert
 * le camp et lie Distribution Nord ; la liste d'essai est d'un autre fournisseur.
 */
class PerimetresTarificationTest {

    private static final LocataireId LOCATAIRE = TarificationFabrique.locataire();
    private static final Pagination PAGINATION = new Pagination(1, 10);
    private static final FournisseurId DE_LA_LISTE = new FournisseurId(LectureTarificationFixe.LISTE.fournisseurId());
    private static final FournisseurId DISTRIBUTION_NORD = new FournisseurId(ReferencesTarificationFixes.DISTRIBUTION_NORD.id());
    private static final SiteId CHANTIER = new SiteId(ReferencesTarificationFixes.CHANTIER.id());

    private final LectureTarificationFixe lecture = new LectureTarificationFixe(LOCATAIRE);
    private final HorlogeReglable horloge = new HorlogeReglable(TarificationFabrique.INSTANT);
    private final VisibiliteTarification visibilite = new VisibiliteTarification(lecture, horloge);
    private final PorteeTarification fournisseurDeLaListe = PorteeTarificationFixe.duFournisseur(DE_LA_LISTE);
    private final PorteeTarification chefDuCamp = PorteeTarificationFixe.desSites(Set.of(LectureTarificationFixe.CAMP));
    private final PorteeTarification chefDuChantier = PorteeTarificationFixe.desSites(Set.of(CHANTIER));

    @Test
    void doitLimiterLesListesDUnFournisseurAuSien() {
        // Act
        new ListerListesPrixGestionnaire(lecture, fournisseurDeLaListe, visibilite).traiter(listes());

        // Assert
        assertThat(lecture.appels()).containsExactly(List.of("listes", LOCATAIRE,
                new CriteresListesPrix(Optional.empty(), false, Optional.of(Set.of(DE_LA_LISTE))), PAGINATION));
    }

    @Test
    void doitLimiterLesListesDUnChefDeSiteAuxFournisseursDesContratsDeSesSites() {
        // Act
        new ListerListesPrixGestionnaire(lecture, chefDuCamp, visibilite).traiter(listes());

        // Assert
        assertThat(lecture.appels()).containsExactly(
                List.of("desservant", LOCATAIRE, Set.of(LectureTarificationFixe.CAMP), TarificationFabrique.AUJOURDHUI),
                List.of("listes", LOCATAIRE, new CriteresListesPrix(Optional.empty(), false, Optional.of(Set.of(DISTRIBUTION_NORD))),
                        PAGINATION));
    }

    @Test
    void doitRendreUnePageVideSansLireQuandAucunContratNeDessertSesSites() {
        // Act
        Page<ListePrixVue> page = new ListerListesPrixGestionnaire(lecture, chefDuChantier, visibilite).traiter(listes());

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isZero();
        assertThat(lecture.appels()).extracting(appel -> appel.getFirst()).containsExactly("desservant");
    }

    @Test
    void doitOuvrirSaListeAuFournisseur() {
        // Act
        Optional<ListePrixVue> liste = new LireListePrixGestionnaire(lecture, fournisseurDeLaListe, visibilite).traiter(laListe());

        // Assert
        assertThat(liste).contains(LectureTarificationFixe.LISTE);
    }

    @Test
    void doitFermerLaListeAuChefDUnSiteQueSonFournisseurNeDessertPas() {
        // Act
        Optional<ListePrixVue> liste = new LireListePrixGestionnaire(lecture, chefDuCamp, visibilite).traiter(laListe());

        // Assert
        assertThat(liste).isEmpty();
    }

    @Test
    void doitFermerLaListeDUnFournisseurAUnAutreFournisseur() {
        // Act
        Optional<ListePrixVue> liste = new LireListePrixGestionnaire(lecture, PorteeTarificationFixe.duFournisseur(DISTRIBUTION_NORD),
                visibilite).traiter(laListe());

        // Assert
        assertThat(liste).isEmpty();
    }

    @Test
    void doitRendreIntrouvablesLesLignesDUneListeHorsDuPerimetre() {
        // Arrange
        ListerLignesPrixGestionnaire lignes = new ListerLignesPrixGestionnaire(lecture, chefDuCamp, visibilite);
        ListerLignesPrixRequete requete = new ListerLignesPrixRequete(LOCATAIRE, new ListePrixId(LectureTarificationFixe.LISTE.id()),
                Optional.empty(), PAGINATION);

        // Act & Assert
        assertThatExceptionOfType(ListePrixIntrouvable.class).isThrownBy(() -> lignes.traiter(requete));
    }

    @Test
    void doitFermerLaListeDesContratsAUnFournisseur() {
        // Arrange
        ListerContratsGestionnaire contrats = new ListerContratsGestionnaire(lecture, fournisseurDeLaListe, visibilite, horloge);
        ListerContratsRequete requete = new ListerContratsRequete(LOCATAIRE, Optional.empty(), PAGINATION);

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> contrats.traiter(requete));
    }

    @Test
    void doitFermerLaFicheDUnContratAUnFournisseur() {
        // Arrange
        LireContratGestionnaire fiche = new LireContratGestionnaire(lecture, fournisseurDeLaListe, visibilite, horloge);
        LireContratRequete requete = new LireContratRequete(LOCATAIRE, new ContratId(LectureTarificationFixe.CONTRAT.id()));

        // Act & Assert
        assertThatExceptionOfType(TarificationHorsPortee.class).isThrownBy(() -> fiche.traiter(requete));
    }

    @Test
    void doitLimiterLesContratsDUnChefDeSiteASesSites() {
        // Act
        new ListerContratsGestionnaire(lecture, chefDuCamp, visibilite, horloge).traiter(new ListerContratsRequete(LOCATAIRE,
                Optional.empty(), PAGINATION));

        // Assert
        assertThat(lecture.appels()).containsExactly(List.of("contrats", LOCATAIRE, new CriteresContrats(Optional.empty(),
                TarificationFabrique.AUJOURDHUI, Optional.of(Set.of(LectureTarificationFixe.CAMP))), PAGINATION));
    }

    @Test
    void doitOuvrirLaFicheDUnContratDeSesSites() {
        // Act
        Optional<ContratDetailVue> fiche = new LireContratGestionnaire(lecture, chefDuCamp, visibilite, horloge).traiter(leContrat());

        // Assert
        assertThat(fiche).isPresent();
    }

    @Test
    void doitFermerLaFicheDUnContratQuiNeDessertPasSesSites() {
        // Act
        Optional<ContratDetailVue> fiche = new LireContratGestionnaire(lecture, chefDuChantier, visibilite, horloge).traiter(leContrat());

        // Assert
        assertThat(fiche).isEmpty();
    }

    @Test
    void doitResumerLaQuarantaineDesSeulesListesDuFournisseur() {
        // Act
        new LireResumeQuarantaineGestionnaire(lecture, fournisseurDeLaListe, visibilite).traiter(new LireResumeQuarantaineRequete(LOCATAIRE));

        // Assert
        assertThat(lecture.appels()).containsExactly(List.of("resume", LOCATAIRE, Optional.of(Set.of(DE_LA_LISTE))));
    }

    @Test
    void doitProposerAuFournisseurLeSeulFournisseurQuIlEstEtAucunSite() {
        // Act
        ReferencesTarificationVue references = new LireReferencesTarificationGestionnaire(new ReferencesTarificationFixes(),
                PorteeTarificationFixe.duFournisseur(DISTRIBUTION_NORD), visibilite).traiter(new LireReferencesTarificationRequete(LOCATAIRE));

        // Assert
        assertThat(references).isEqualTo(new ReferencesTarificationVue(List.of(ReferencesTarificationFixes.DISTRIBUTION_NORD), List.of(),
                "FOURNISSEUR"));
    }

    @Test
    void doitProposerAuChefDeSiteLesFournisseursEtLesSitesDeSonPerimetre() {
        // Act
        ReferencesTarificationVue camp = new LireReferencesTarificationGestionnaire(new ReferencesTarificationFixes(), chefDuCamp,
                visibilite).traiter(new LireReferencesTarificationRequete(LOCATAIRE));

        // Assert
        assertThat(camp).isEqualTo(new ReferencesTarificationVue(List.of(ReferencesTarificationFixes.DISTRIBUTION_NORD),
                List.of(ReferencesTarificationFixes.CAMP), "SITES"));
    }

    @Test
    void doitNeProposerAucunFournisseurAuChefDUnSiteSansContrat() {
        // Act
        ReferencesTarificationVue chantier = new LireReferencesTarificationGestionnaire(new ReferencesTarificationFixes(), chefDuChantier,
                visibilite).traiter(new LireReferencesTarificationRequete(LOCATAIRE));

        // Assert
        assertThat(chantier).isEqualTo(new ReferencesTarificationVue(List.of(), List.of(ReferencesTarificationFixes.CHANTIER), "SITES"));
    }

    @Test
    void doitLaisserLireLeSeuilAuFournisseur() {
        // Act
        ParametresTarificationVue parametres = new LireParametresTarificationGestionnaire(new ParametresTarificationRepositoryMemoire(),
                fournisseurDeLaListe).traiter(new LireParametresTarificationRequete(LOCATAIRE));

        // Assert
        assertThat(parametres.seuilVariation()).isEqualTo(25);
    }

    @Test
    void doitVoirToutAvecLePerimetreDuTenant() {
        // Arrange
        Optional<Set<FournisseurId>> tous = Optional.empty();

        // Act
        boolean voit = VisibiliteTarification.voit(tous, new FournisseurId(UUID.randomUUID()));

        // Assert
        assertThat(voit).isTrue();
    }

    @Test
    void doitVoirTousLesContratsAvecLePerimetreDuTenant() {
        // Act
        boolean voit = VisibiliteTarification.voitUnDe(Optional.empty(), List.of());

        // Assert
        assertThat(voit).isTrue();
    }

    @Test
    void doitNePasVoirUnContratQuiNeDessertAucunDeSesSites() {
        // Act
        boolean voit = VisibiliteTarification.voitUnDe(Optional.of(Set.of(CHANTIER)), List.of(LectureTarificationFixe.CAMP));

        // Assert
        assertThat(voit).isFalse();
    }

    private static LireListePrixRequete laListe() {
        return new LireListePrixRequete(LOCATAIRE, new ListePrixId(LectureTarificationFixe.LISTE.id()));
    }

    private static LireContratRequete leContrat() {
        return new LireContratRequete(LOCATAIRE, new ContratId(LectureTarificationFixe.CONTRAT.id()));
    }

    private static ListerListesPrixRequete listes() {
        return new ListerListesPrixRequete(LOCATAIRE, Optional.empty(), false, PAGINATION);
    }
}
