package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.CanalFournisseurDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.CanalFournisseurJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Canaux d'envoi écrits sur la version lue (ADR 0040) en HQL (ADR 0189) : insertion sur la version 0 (sans effet si la ligne existe),
 * sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la version courante nomme son auteur.
 */
@Repository
public class CanalFournisseurRepositoryAdaptateur implements CanalFournisseurRepository, CanalFournisseurLecture {

    private static final String INSERTION = """
            insert into CanalFournisseurJpa (locataireId, fournisseurId, courriel, version, modifiePar, modifieLe)
            values (:locataire, :fournisseur, :courriel, :version, :par, :le) on conflict (locataireId, fournisseurId) do nothing
            """;
    private static final String MISE_A_JOUR = """
            update CanalFournisseurJpa c set c.courriel = :courriel, c.version = :version, c.modifiePar = :par, c.modifieLe = :le
            where c.locataireId = :locataire and c.fournisseurId = :fournisseur and c.version = :versionLue
            """;

    private final CanalFournisseurDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CanalFournisseurRepositoryAdaptateur(CanalFournisseurDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CanalVue> canal(LocataireId locataire, FournisseurId fournisseur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndFournisseurId(locataire.valeur(), fournisseur.valeur())
                .map(ligne -> new CanalVue(Optional.ofNullable(ligne.courriel()), ligne.version()));
    }

    @Override
    @Transactional
    public void enregistrer(CanalFournisseur canal, VersionAgregat versionLue) {
        portee.appliquer(canal.locataire());
        boolean estPremier = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createQuery(estPremier ? INSERTION : MISE_A_JOUR);
        if (!estPremier) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = canal.revision();
        int ecrites = ecriture.setParameter("locataire", canal.locataire().valeur()).setParameter("fournisseur", canal.fournisseur().valeur())
                .setParameter("courriel", canal.courriel().map(AdresseCourriel::valeur).orElse(null))
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw concurrente(depot.findByLocataireIdAndFournisseurId(canal.locataire().valeur(), canal.fournisseur().valeur()), revision);
        }
    }

    /** La version courante nomme son auteur ; un canal disparu entre-temps (impossible sans suppression) nomme la révision tentée. */
    private static ModificationConcurrente concurrente(Optional<CanalFournisseurJpa> courant, Revision tentee) {
        return courant.map(ligne -> new ModificationConcurrente(Optional.of(ligne.modifiePar()), ligne.modifieLe()))
                .orElseGet(() -> new ModificationConcurrente(Optional.empty(), tentee.le()));
    }
}
