package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DispositionVue;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.depot.DispositionDepot;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa.DispositionJpa;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Demandes de disposition sur Spring Data JPA (ADR 0009) : ajout, approbation, lecture paginée ; tenant appliqué (RLS). */
@Repository
public class DispositionRepositoryAdaptateur implements DispositionRepository, DispositionLecture {

    private final DispositionDepot depot;
    private final PorteeLocataire portee;

    public DispositionRepositoryAdaptateur(DispositionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Disposition disposition) {
        Disposition.Demande demande = disposition.demande();
        portee.appliquer(demande.locataire());
        depot.saveAndFlush(new DispositionJpa(new DispositionJpa.Cle(demande.locataire().valeur(), demande.id().valeur()),
                new DispositionJpa.Demande(demande.categorie().name(), demande.demandeur().sujet(), demande.le())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Disposition> charger(LocataireId locataire, DispositionId disposition) {
        portee.appliquer(locataire);
        return depot.findById(new DispositionJpa.Cle(locataire.valeur(), disposition.valeur())).map(DispositionRepositoryAdaptateur::domaine);
    }

    @Override
    @Transactional
    public void mettreAJour(Disposition disposition) {
        Disposition.Demande demande = disposition.demande();
        portee.appliquer(demande.locataire());
        DispositionJpa jpa = depot.findById(new DispositionJpa.Cle(demande.locataire().valeur(), demande.id().valeur()))
                .orElseThrow(DispositionIntrouvable::new);
        disposition.approbation().ifPresent(approbation -> jpa.approuver(new DispositionJpa.Approbation(approbation.approbateur().sujet(),
                approbation.le(), approbation.volume())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DispositionVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<DispositionJpa> page = depot.recentes(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(DispositionRepositoryAdaptateur::vue).toList(), pagination.page(),
                pagination.taille(), page.getTotalElements());
    }

    private static Disposition domaine(DispositionJpa jpa) {
        DispositionJpa.Demande demande = jpa.demande();
        return new Disposition(new Disposition.Demande(new DispositionId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()),
                CategorieRetention.valueOf(demande.categorie()), new Acteur(demande.par()), demande.le()),
                Optional.ofNullable(jpa.approbation()).map(approbation -> new Disposition.Approbation(new Acteur(approbation.par()),
                        approbation.le(), approbation.volume())));
    }

    private static DispositionVue vue(DispositionJpa jpa) {
        DispositionJpa.Demande demande = jpa.demande();
        String famille = CategorieRetention.parNom(demande.categorie()).map(categorie -> categorie.famille().name()).orElse("INCONNUE");
        return new DispositionVue(jpa.cle().id(), demande.categorie(), famille, new DispositionVue.Demande(demande.par(), demande.le()),
                Optional.ofNullable(jpa.approbation()).map(approbation -> new DispositionVue.Approbation(approbation.par(), approbation.le(),
                        approbation.volume())));
    }
}
