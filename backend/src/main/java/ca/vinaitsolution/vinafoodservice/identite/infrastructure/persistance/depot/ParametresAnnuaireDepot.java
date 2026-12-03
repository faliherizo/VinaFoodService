package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresAnnuaireJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant ; aucune suppression exposée. L'écriture conditionnelle (version lue) passe par l'adaptateur. */
public interface ParametresAnnuaireDepot extends Repository<ParametresAnnuaireJpa, UUID> {

    Optional<ParametresAnnuaireJpa> findByLocataireId(UUID locataireId);

    /** Crée la ligne vide (version 0) du tenant si elle manque. */
    @Modifying
    @Query(value = "INSERT INTO identite.parametres_annuaire (locataire_id) VALUES (:locataire) ON CONFLICT (locataire_id) DO NOTHING",
            nativeQuery = true)
    void initialiser(@Param("locataire") UUID locataire);
}
