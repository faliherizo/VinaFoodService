package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.depot.ParametresFinanceDepot;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.FinancePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres financiers du tenant (HQL, ADR 0189), écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la
 * ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresFinanceRepositoryAdaptateur implements ParametresFinanceRepository {

    private static final String INSERTION = """
            insert into ParametresFinanceJpa (locataireId, seuilApprobation, deviseTenue, version, modifiePar, modifieLe)
            values (:locataire, :seuil, :devise, :version, :par, :le) on conflict (locataireId) do nothing""";
    private static final String MISE_A_JOUR = """
            update ParametresFinanceJpa p set p.seuilApprobation = :seuil, p.deviseTenue = :devise, p.version = :version,
                   p.modifiePar = :par, p.modifieLe = :le
            where p.locataireId = :locataire and p.version = :versionLue""";

    private final ParametresFinanceDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresFinanceRepositoryAdaptateur(ParametresFinanceDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresFinance> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(FinancePersistanceMappeur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresFinance parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createQuery(estPremiere ? INSERTION : MISE_A_JOUR);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("seuil", parametres.seuil().montant().orElse(null))
                .setParameter("devise", parametres.deviseTenue().code())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresFinance.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}
