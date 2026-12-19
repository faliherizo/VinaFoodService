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

/** Pièces jointes des demandes (Hibernate, requêtes natives ; VF-41) en ajout seul, dans la portée du tenant. */
@Repository
public class PiecesJointesAdaptateur implements PiecesJointesRepository {

    static final String COLONNES = "id, nom, type_media, taille, empreinte, deposee_par, deposee_le";
    static final String INSERTION = """
            INSERT INTO finance.piece_jointe_demande (locataire_id, id, demande_id, nom, type_media, taille, empreinte, deposee_par,
                                                      deposee_le)
            VALUES (:locataire, :id, :demande, :nom, :type, :taille, :empreinte, :par, :le)""";
    static final String NOMBRE = "SELECT count(*) FROM finance.piece_jointe_demande WHERE locataire_id = :locataire AND demande_id = :demande";
    static final String LISTE = "SELECT " + COLONNES + " FROM finance.piece_jointe_demande WHERE locataire_id = :locataire "
            + "AND demande_id = :demande ORDER BY deposee_le, id";
    static final String PIECE = "SELECT " + COLONNES + " FROM finance.piece_jointe_demande WHERE locataire_id = :locataire "
            + "AND demande_id = :demande AND id = :id";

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
        entites.createNativeQuery(INSERTION).setParameter("locataire", piece.locataire().valeur()).setParameter("id", piece.id().valeur())
                .setParameter("demande", piece.demande().valeur()).setParameter("nom", fichier.nom().valeur())
                .setParameter("type", fichier.format().typeMedia()).setParameter("taille", fichier.taille())
                .setParameter("empreinte", fichier.empreinte()).setParameter("par", piece.depot().par().sujet())
                .setParameter("le", piece.depot().le()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public long nombre(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        return ((Number) entites.createNativeQuery(NOMBRE).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).getSingleResult()).longValue();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PieceJointe> lister(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(LISTE).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> piece(locataire, demande, colonnes)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PieceJointe> charger(LocataireId locataire, DemandeId demande, PieceJointeId piece) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(PIECE).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).setParameter("id", piece.valeur()).getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> piece(locataire, demande, colonnes)).findFirst();
    }

    private static PieceJointe piece(LocataireId locataire, DemandeId demande, Object[] colonnes) {
        return new PieceJointe(locataire, demande, new PieceJointeId((UUID) colonnes[0]), new PieceJointe.Fichier(
                new NomPieceJointe((String) colonnes[1]), FormatPieceJointe.parTypeMedia((String) colonnes[2]).orElseThrow(),
                ((Number) colonnes[3]).intValue(), colonnes[4].toString()), new PieceJointe.Depot(new Acteur((String) colonnes[5]),
                (Instant) colonnes[6]));
    }
}
