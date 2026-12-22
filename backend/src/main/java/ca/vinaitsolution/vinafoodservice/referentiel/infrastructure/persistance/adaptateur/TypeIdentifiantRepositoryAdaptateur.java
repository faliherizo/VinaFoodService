package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeTypeIdentifiantDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.TypeIdentifiantId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.depot.TypeIdentifiantDepot;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantJpaMappeur;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur.TypeIdentifiantPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Chaque requête filtre explicitement sur le tenant ; la RLS le garantit en second rideau (ADR 0004). */
@Repository
public class TypeIdentifiantRepositoryAdaptateur implements TypeIdentifiantRepository {

    private final TypeIdentifiantDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final TypeIdentifiantJpaMappeur lignes;

    public TypeIdentifiantRepositoryAdaptateur(TypeIdentifiantDepot depot, EntityManager entites, PorteeLocataire portee,
                                               TypeIdentifiantJpaMappeur lignes) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.lignes = lignes;
    }

    @Override
    @Transactional
    public void ajouter(TypeIdentifiant type) {
        portee.appliquer(type.locataire());
        try {
            entites.persist(lignes.jpa(TypeIdentifiantPersistanceMappeur.enregistrement(type)));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeTypeIdentifiantDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(TypeIdentifiant type) {
        portee.appliquer(type.locataire());
        depot.modifierActivation(lignes.jpa(TypeIdentifiantPersistanceMappeur.enregistrement(type)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TypeIdentifiant> charger(LocataireId locataire, TypeIdentifiantId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(lignes::enregistrement)
                .map(TypeIdentifiantPersistanceMappeur::agregat);
    }
}
