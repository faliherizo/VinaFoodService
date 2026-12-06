package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.AffecterPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerPartenaireCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.TerminerAffectationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.AffecterPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerPartenaireGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.TerminerAffectationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerAffectationsRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerPartenairesRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerAffectationsGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.ListerPartenairesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.PartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.AffectationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.EtatAffectation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PartenaireId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Inscription des partenaires, affectations et fins sur doublures (VF-01b, CA-1 à CA-5). */
class CommandesPartenairesTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final Optional<LocalDate> DEBUT = Optional.of(LocalDate.parse("2026-01-01"));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PartenaireMemoire partenaires = new PartenaireMemoire();
    private final InstallationRepositoryMemoire installations = new InstallationRepositoryMemoire();
    private final CreerPartenaireGestionnaire creation = new CreerPartenaireGestionnaire(partenaires, UUID::randomUUID);
    private final AffecterPartenaireGestionnaire affectation = affectation(TOUT_LE_TENANT);
    private final TerminerAffectationGestionnaire fin = new TerminerAffectationGestionnaire(partenaires, TOUT_LE_TENANT);
    private final HorlogeReglable horloge = new HorlogeReglable(Instant.parse("2026-06-01T12:00:00Z"));
    private final Installation site = siteEnregistre();

    @Test
    void doitInscrireUnPartenaireAvecSonNumeroExterne() {
        // Act
        PartenaireId id = creation.traiter(new CreerPartenaireCommande(locataire, "FOURNISSEUR", "DIST", "Distribution Nord",
                Optional.of("F-0042")));

        // Assert
        assertThat(new ListerPartenairesGestionnaire(partenaires, TOUT_LE_TENANT).traiter(new ListerPartenairesRequete(locataire)))
                .containsExactly(new PartenaireVue(id.valeur(), "DIST", "Distribution Nord", "FOURNISSEUR", Optional.of("F-0042")));
    }

    @Test
    void doitNeMontrerAUnFournisseurRattacheQueSaPropreOrganisation() {
        // Arrange
        PartenaireId sien = creation.traiter(new CreerPartenaireCommande(locataire, "FOURNISSEUR", "DIST", "Distribution Nord", Optional.empty()));
        creation.traiter(new CreerPartenaireCommande(locataire, "FOURNISSEUR", "SUD", "Aliments Sud", Optional.empty()));
        creation.traiter(new CreerPartenaireCommande(locataire, "PRESTATAIRE", "BOREALE", "Cuisine boréale", Optional.empty()));
        ListerPartenairesGestionnaire liste = new ListerPartenairesGestionnaire(partenaires, rattacheA(sien));

        // Act
        List<PartenaireVue> vus = liste.traiter(new ListerPartenairesRequete(locataire));

        // Assert
        assertThat(vus).extracting(PartenaireVue::code).containsExactly("DIST");
    }

    @Test
    void doitMontrerTousLesPartenairesAuDonneurDOrdre() {
        // Arrange
        creation.traiter(new CreerPartenaireCommande(locataire, "FOURNISSEUR", "DIST", "Distribution Nord", Optional.empty()));
        creation.traiter(new CreerPartenaireCommande(locataire, "PRESTATAIRE", "BOREALE", "Cuisine boréale", Optional.empty()));

        // Act
        List<PartenaireVue> vus = new ListerPartenairesGestionnaire(partenaires, TOUT_LE_TENANT).traiter(new ListerPartenairesRequete(locataire));

        // Assert
        assertThat(vus).extracting(PartenaireVue::code).containsExactly("BOREALE", "DIST");
    }

    @Test
    void doitRendreToutesLesErreursDeChampDUneInscription() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(new CreerPartenaireCommande(locataire,
                        "TRAITEUR", "dist nord", "D", Optional.of(" "))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .extracting("champ").containsExactly("code", "nom", "nature", "numeroExterne");
    }

    @Test
    void doitAffecterUnPrestataireEtLister() {
        // Arrange
        PartenaireId prestataire = prestataire();

        // Act
        AffectationId id = affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));

        // Assert
        assertThat(lister(prestataire)).containsExactly(new AffectationVue(id.valeur(), site.id().valeur(), DEBUT.orElseThrow(),
                Optional.empty(), EtatAffectation.EN_COURS));
    }

    @Test
    void doitListerLesAffectationsLesPlusRecentesDAbord() {
        // Arrange
        PartenaireId prestataire = prestataire();
        affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.of(LocalDate.parse("2026-03-01"))));
        affectation.traiter(commande(prestataire, Optional.of(site.id()), Optional.of(LocalDate.parse("2026-05-01")), Optional.empty()));

        // Act
        List<AffectationVue> affectations = lister(prestataire);

        // Assert
        assertThat(affectations).extracting(AffectationVue::debut)
                .containsExactly(LocalDate.parse("2026-05-01"), LocalDate.parse("2026-01-01"));
    }

    @Test
    void doitExigerLeSiteEtLeDebutDUneAffectation() {
        // Arrange
        PartenaireId prestataire = prestataire();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> affectation.traiter(commande(prestataire, Optional.empty(),
                        Optional.empty(), Optional.empty())))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(
                        new ErreurChamp("installationId", "organisation.affectation.site-requis"),
                        new ErreurChamp("debut", "organisation.affectation.debut-requis"));
    }

    @Test
    void doitRefuserUneFinQuiPrecedeLeDebutParChamp() {
        // Arrange
        PartenaireId prestataire = prestataire();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> affectation.traiter(commande(prestataire,
                        Optional.of(site.id()), DEBUT, Optional.of(LocalDate.parse("2025-12-01")))))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("fin", "organisation.affectation.periode-invalide"));
    }

    @Test
    void doitRefuserUnPartenaireInconnu() {
        // Act & Assert
        assertThatExceptionOfType(PartenaireIntrouvable.class).isThrownBy(() -> affectation.traiter(commande(
                new PartenaireId(UUID.randomUUID()), Optional.of(site.id()), DEBUT, Optional.empty())));
    }

    @Test
    void doitRefuserUnSiteInconnuOuHorsDeLaPortee() {
        // Arrange
        PartenaireId prestataire = prestataire();
        AffecterPartenaireGestionnaire horsPortee = affectation(AUCUN_SITE);

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande(prestataire,
                Optional.of(site.id()), DEBUT, Optional.empty())));
    }

    @Test
    void doitRefuserUnSiteDUnAutreTenant() {
        // Arrange
        PartenaireId prestataire = prestataire();
        Installation ailleurs = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()), "AILLEURS");
        installations.ajouter(ailleurs);

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> affectation.traiter(commande(prestataire,
                Optional.of(ailleurs.id()), DEBUT, Optional.empty())));
    }

    @Test
    void doitTerminerUneAffectation() {
        // Arrange
        PartenaireId prestataire = prestataire();
        AffectationId id = affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));

        // Act
        fin.traiter(new TerminerAffectationCommande(locataire, prestataire, id, Optional.of(LocalDate.parse("2026-09-01"))));

        // Assert
        assertThat(lister(prestataire)).singleElement().extracting(AffectationVue::estOuverte, AffectationVue::etat)
                .containsExactly(false, EtatAffectation.EN_COURS);
    }

    @Test
    void doitExigerLaDateDeFin() {
        // Arrange
        PartenaireId prestataire = prestataire();
        AffectationId id = affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> fin.traiter(new TerminerAffectationCommande(locataire,
                        prestataire, id, Optional.empty())))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("date", "organisation.affectation.date-requise"));
    }

    @Test
    void doitRefuserDeTerminerUneAffectationDUnAutrePartenaire() {
        // Arrange
        PartenaireId prestataire = prestataire();
        AffectationId id = affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));
        TerminerAffectationCommande ailleurs = new TerminerAffectationCommande(locataire, new PartenaireId(UUID.randomUUID()), id,
                Optional.of(LocalDate.parse("2026-09-01")));

        // Act & Assert
        assertThatExceptionOfType(AffectationIntrouvable.class).isThrownBy(() -> fin.traiter(ailleurs));
    }

    @Test
    void doitRefuserDeTerminerUneAffectationDUnSiteHorsDeLaPortee() {
        // Arrange
        PartenaireId prestataire = prestataire();
        AffectationId id = affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));
        TerminerAffectationGestionnaire horsPortee = new TerminerAffectationGestionnaire(partenaires, AUCUN_SITE);
        TerminerAffectationCommande commande = new TerminerAffectationCommande(locataire, prestataire, id,
                Optional.of(LocalDate.parse("2026-09-01")));

        // Act & Assert
        assertThatExceptionOfType(AffectationIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitTaireLesAffectationsDesSitesHorsDeLaPortee() {
        // Arrange
        PartenaireId prestataire = prestataire();
        affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.empty()));
        ListerAffectationsGestionnaire horsPortee = new ListerAffectationsGestionnaire(partenaires, horloge, AUCUN_SITE);

        // Act
        List<AffectationVue> vues = horsPortee.traiter(new ListerAffectationsRequete(locataire, prestataire));

        // Assert
        assertThat(vues).isEmpty();
    }

    @Test
    void doitDaterLEtatDesAffectationsAuJourDeLHorloge() {
        // Arrange
        PartenaireId prestataire = prestataire();
        affectation.traiter(commande(prestataire, Optional.of(site.id()), Optional.of(LocalDate.parse("2026-07-01")), Optional.empty()));
        affectation.traiter(commande(prestataire, Optional.of(site.id()), DEBUT, Optional.of(LocalDate.parse("2026-03-01"))));

        // Act
        List<AffectationVue> vues = lister(prestataire);

        // Assert
        assertThat(vues).extracting(AffectationVue::etat).containsExactly(EtatAffectation.A_VENIR, EtatAffectation.TERMINEE);
    }

    @Test
    void doitRefuserDeListerLesAffectationsDUnPartenaireInconnu() {
        // Arrange
        ListerAffectationsGestionnaire liste = new ListerAffectationsGestionnaire(partenaires, horloge, TOUT_LE_TENANT);
        ListerAffectationsRequete requete = new ListerAffectationsRequete(locataire, new PartenaireId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(PartenaireIntrouvable.class).isThrownBy(() -> liste.traiter(requete));
    }

    private PartenaireId prestataire() {
        return creation.traiter(new CreerPartenaireCommande(locataire, "PRESTATAIRE", "BOREALE", "Cuisine boréale", Optional.empty()));
    }

    private List<AffectationVue> lister(PartenaireId partenaire) {
        return new ListerAffectationsGestionnaire(partenaires, horloge, TOUT_LE_TENANT)
                .traiter(new ListerAffectationsRequete(locataire, partenaire));
    }

    private AffecterPartenaireCommande commande(PartenaireId partenaire, Optional<InstallationId> installation, Optional<LocalDate> debut,
                                                Optional<LocalDate> fin) {
        return new AffecterPartenaireCommande(locataire, partenaire, installation, new AffecterPartenaireCommande.Periode(debut, fin));
    }

    /** Portée d'un utilisateur rattaché à ce fournisseur : aucune installation, le fournisseur résolu côté serveur (ADR 0139). */
    private static PorteeUtilisateur rattacheA(PartenaireId fournisseur) {
        return new PorteeUtilisateur() {
            @Override
            public Optional<Set<UUID>> installationsAutorisees(String permission) {
                return Optional.of(Set.of());
            }

            @Override
            public Optional<String> fournisseurRattache() {
                return Optional.of(fournisseur.valeur().toString());
            }
        };
    }

    private AffecterPartenaireGestionnaire affectation(PorteeUtilisateur portee) {
        return new AffecterPartenaireGestionnaire(new AffecterPartenaireGestionnaire.Depots(partenaires, installations, partenaires),
                UUID::randomUUID, portee);
    }

    private Installation siteEnregistre() {
        Installation nouveau = OrganisationFabrique.installation(locataire, "CAMP");
        installations.ajouter(nouveau);
        return nouveau;
    }
}
