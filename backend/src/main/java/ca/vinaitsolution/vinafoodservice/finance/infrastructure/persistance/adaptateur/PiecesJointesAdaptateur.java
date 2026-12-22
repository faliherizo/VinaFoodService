package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PiecesJointesRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Pièces jointes des demandes (HQL, ADR 0189 ; VF-41) en ajout seul, dans la portée du tenant. */
@Repository
public class PiecesJointesAdaptateur implements PiecesJointesRepository {

    static final String COLONNES = "select p.id, p.nom, p.typeMedia, p.taille, p.empreinte, p.deposeePar, p.deposeeLe ";
    static final String INSERTION = """
            insert into PieceJointeDemandeJpa (locataireId, id, demandeId, nom, typeMedia, taille, empreinte, deposeePar, deposeeLe)
            values (:locataire, :id, :demande, :nom, :type, :taille, :empreinte, :par, :le)""";
    static final String NOMBRE = """
            select count(*) from PieceJointeDemandeJpa p where p.locataireId = :locataire and p.demandeId = :demande""";
    static final String LISTE = COLONNES + """
            from PieceJointeDemandeJpa p where p.locataireId = :locataire and p.demandeId = :demande order by p.deposeeLe, p.id""";
    static final String PIECE = COLONNES + """
            from PieceJointeDemandeJpa p where p.locataireId = :locataire and p.demandeId = :demande and p.id = :id""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PiecesJointesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(PieceJointe piece) {
        portee.appliquer(piece.locataire());
        PieceJointe.Fichier fichier = piece.fichier();
        entites.createQuery(INSERTION).setParameter("locataire", piece.locataire().valeur()).setParameter("id", piece.id().valeur())
                .setParameter("demande", piece.demande().valeur()).setParameter("nom", fichier.nom().valeur())
                .setParameter("type", fichier.format().typeMedia()).setParameter("taille", fichier.taille())
                .setParameter("empreinte", fichier.empreinte()).setParameter("par", piece.depot().par().sujet())
                .setParameter("le", piece.depot().le()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public long nombre(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        return entites.createQuery(NOMBRE, Long.class).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PieceJointe> lister(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        return entites.createQuery(LISTE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).getResultList().stream()
                .map(colonnes -> piece(locataire, demande, colonnes)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PieceJointe> charger(LocataireId locataire, DemandeId demande, PieceJointeId piece) {
        portee.appliquer(locataire);
        return entites.createQuery(PIECE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).setParameter("id", piece.valeur()).getResultList().stream()
                .map(colonnes -> piece(locataire, demande, colonnes)).findFirst();
    }

    private static PieceJointe piece(LocataireId locataire, DemandeId demande, Object[] colonnes) {
        return new PieceJointe(locataire, demande, new PieceJointeId((UUID) colonnes[0]), new PieceJointe.Fichier(
                new NomPieceJointe((String) colonnes[1]), FormatPieceJointe.parTypeMedia((String) colonnes[2]).orElseThrow(),
                ((Number) colonnes[3]).intValue(), colonnes[4].toString()), new PieceJointe.Depot(new Acteur((String) colonnes[5]),
                (Instant) colonnes[6]));
    }
}
