package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres du contrôle des prix du tenant (HQL, ADR 0189), écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans
 * effet si la ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresControleRepositoryAdaptateur implements ParametresControleRepository {

    private static final String LECTURE = """
            select p.tolerancePourcentage, p.toleranceMontant, p.seuilDoubleControle, p.version, p.modifiePar, p.modifieLe,
                   p.reponseDemandes
            from ParametresControleJpa p where p.locataireId = :locataire""";
    private static final String INSERTION = """
            insert into ParametresControleJpa (locataireId, tolerancePourcentage, toleranceMontant, seuilDoubleControle, version,
                                               modifiePar, modifieLe, reponseDemandes)
            values (:locataire, :pourcentage, :montant, :seuil, :version, :par, :le, :reponseDemandes)
            on conflict (locataireId) do nothing""";
    private static final String MISE_A_JOUR = """
            update ParametresControleJpa p set p.tolerancePourcentage = :pourcentage, p.toleranceMontant = :montant,
                   p.seuilDoubleControle = :seuil, p.version = :version, p.modifiePar = :par, p.modifieLe = :le,
                   p.reponseDemandes = :reponseDemandes
            where p.locataireId = :locataire and p.version = :versionLue""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresControleRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresControle> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return entites.createQuery(LECTURE, Object[].class).setParameter("locataire", locataire.valeur()).getResultList().stream()
                .findFirst().map(colonnes -> ControlePrixPersistanceMappeur.parametres(locataire, colonnes));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresControle parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createQuery(estPremiere ? INSERTION : MISE_A_JOUR);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("pourcentage", parametres.tolerance().pourcentage()).setParameter("montant", parametres.tolerance().montant())
                .setParameter("seuil", parametres.seuil().montant().orElse(null))
                .setParameter("reponseDemandes", parametres.reponseDemandes().name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresControle.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}
