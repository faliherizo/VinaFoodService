package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AppartenanceModifieeEntreTemps;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AppartenanceOrganisationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AppartenancePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Appartenances datées des utilisateurs aux organisations, dans la portée RLS du tenant (ADR 0201). Chaque écriture vise la période
 * lue encore en cours ; une période changée entre-temps (aucune ligne touchée), ou une seconde période en cours (index unique
 * partiel), rend le changement caduc.
 */
@Repository
public class AppartenanceOrganisationRepositoryAdaptateur implements AppartenanceOrganisationRepository, AppartenanceOrganisationLecture {

    private final AppartenanceOrganisationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AppartenanceOrganisationRepositoryAdaptateur(AppartenanceOrganisationDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AppartenanceOrganisation> enCours(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.enCours(locataire.valeur(), utilisateur.valeur()).map(AppartenancePersistanceMappeur::appartenance);
    }

    @Override
    @Transactional
    public void appliquer(LocataireId locataire, ChangementAppartenance changement) {
        portee.appliquer(locataire);
        switch (changement) {
            case ChangementAppartenance.Aucun aucun -> {
                // Rien à écrire : même cible, ou aucune période en cours.
            }
            case ChangementAppartenance.Ouverture(AppartenanceOrganisation ouverte) -> ouvrir(ouverte);
            case ChangementAppartenance.Correction(AppartenanceOrganisation corrigee) -> exiger(depot.corriger(locataire.valeur(),
                    corrigee.id().valeur(), AppartenancePersistanceMappeur.estDonneurDOrdre(corrigee.cible()),
                    AppartenancePersistanceMappeur.partenaire(corrigee.cible())));
            case ChangementAppartenance.Succession(AppartenanceOrganisation terminee, AppartenanceOrganisation ouverte) -> {
                terminer(terminee);
                ouvrir(ouverte);
            }
            case ChangementAppartenance.Terminaison(AppartenanceOrganisation terminee) -> terminer(terminee);
            case ChangementAppartenance.Retrait(AppartenanceOrganisation retiree) -> exiger(depot.retirer(locataire.valeur(), retiree.id().valeur()));
        }
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<AppartenanceVue> historique(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.historique(locataire.valeur(), utilisateur.valeur(), Limit.of(ReferentielBorne.MAXIMUM)).stream()
                .map(AppartenancePersistanceMappeur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CibleAppartenance> cibleDuSujet(LocataireId locataire, String sujet, LocalDate jour) {
        portee.appliquer(locataire);
        return depot.enVigueurDuSujet(locataire.valeur(), sujet, jour, Limit.of(1)).stream().findFirst()
                .map(AppartenancePersistanceMappeur::cible);
    }

    private void ouvrir(AppartenanceOrganisation ouverte) {
        try {
            entites.persist(AppartenancePersistanceMappeur.ligne(ouverte));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, AppartenanceModifieeEntreTemps::new);
        }
    }

    private void terminer(AppartenanceOrganisation terminee) {
        exiger(depot.terminer(terminee.locataire().valeur(), terminee.id().valeur(), terminee.periode().fin().orElseThrow()));
    }

    private static void exiger(int lignes) {
        if (lignes != 1) {
            throw new AppartenanceModifieeEntreTemps();
        }
    }
}
