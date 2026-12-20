package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ControlePrixSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Paramètres du contrôle des prix du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresControleRepositoryAdaptateur implements ParametresControleRepository {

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
        List<?> lignes = entites.createNativeQuery(ControlePrixSql.PARAMETRES).setParameter("locataire", locataire.valeur()).getResultList();
        return lignes.stream().map(Object[].class::cast).findFirst()
                .map(colonnes -> ControlePrixPersistanceMappeur.parametres(locataire, colonnes));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresControle parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? ControlePrixSql.INSERTION_PARAMETRES : ControlePrixSql.MISE_A_JOUR_PARAMETRES);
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
