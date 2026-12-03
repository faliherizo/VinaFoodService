package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinafoodservice.portabilite.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.entite.DemandeExport;
import ca.vinaitsolution.vinafoodservice.portabilite.domaine.port.RegistreExportsRepository;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.depot.ExportDepot;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.jpa.ExportJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Registre des exports sur Spring Data JPA (ADR 0009) : ajout seul, lecture paginée ; tenant appliqué (RLS). */
@Repository
public class RegistreExportsRepositoryAdaptateur implements RegistreExportsRepository, ExportLecture {

    private final ExportDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RegistreExportsRepositoryAdaptateur(ExportDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void consigner(DemandeExport demande) {
        portee.appliquer(demande.locataire());
        entites.persist(new ExportJpa(new ExportJpa.Cle(demande.locataire().valeur(), demande.id().valeur()),
                new ExportJpa.Demande(demande.acteur().sujet(), demande.motif().valeur()), demande.demandeeLe()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExportVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ExportJpa> page = depot.recents(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(jpa -> new ExportVue(jpa.id(), jpa.acteur(), jpa.motif(), jpa.demandeeLe()))
                .toList(), pagination.page(), pagination.taille(), page.getTotalElements());
    }
}
