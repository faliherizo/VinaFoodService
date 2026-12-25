package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ApprovisionnementPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Avenants en ajout seul (VF-92, ADR 0206), insérés par {@code persist} et écrits aussitôt ({@code flush}) : le déclencheur des lignes
 * de la commande, mises à jour ensuite dans la même transaction, les lit. Un numéro déjà pris (deux avenants simultanés) est refusé
 * par l'unicité {@code (commande, numéro)} : écriture concurrente ; toute autre erreur remonte intacte.
 */
@Repository
public class AvenantRepositoryAdaptateur implements AvenantRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public AvenantRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CommandeFournisseur commande, Avenant avenant) {
        portee.appliquer(commande.locataire());
        entites.persist(ApprovisionnementPersistanceMappeur.entite(commande, avenant));
        ApprovisionnementPersistanceMappeur.lignes(commande, avenant).forEach(entites::persist);
        try {
            entites.flush();
        } catch (PersistenceException erreur) {
            throw ViolationUnicite.traduire(erreur, () -> new ModificationConcurrente(Optional.empty(), avenant.acte().le()));
        }
    }
}
