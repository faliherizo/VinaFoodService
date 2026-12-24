package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AppartenanceOrganisationJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Historique des appartenances des utilisateurs du tenant (VF-01c, ADR 0201). Les écritures ne touchent que la période encore en
 * cours ({@code fin is null}) : une période terminée entre la lecture et l'écriture n'est pas réécrite, l'adaptateur le voit au nombre
 * de lignes.
 */
public interface AppartenanceOrganisationDepot extends Repository<AppartenanceOrganisationJpa, UUID> {

    @Query("""
            select a from AppartenanceOrganisationJpa a
            where a.locataireId = :locataire and a.utilisateurId = :utilisateur and a.fin is null""")
    Optional<AppartenanceOrganisationJpa> enCours(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur);

    /** Périodes de l'utilisateur, de la plus récente à la plus ancienne. */
    @Query("""
            select a from AppartenanceOrganisationJpa a
            where a.locataireId = :locataire and a.utilisateurId = :utilisateur order by a.debut desc, a.id""")
    List<AppartenanceOrganisationJpa> historique(@Param("locataire") UUID locataire, @Param("utilisateur") UUID utilisateur, Limit limite);

    /** Période de l'utilisateur de ce sujet en vigueur ce jour : début inclus, fin exclue. */
    @Query("""
            select a from AppartenanceOrganisationJpa a
            join UtilisateurJpa u on u.locataireId = a.locataireId and u.id = a.utilisateurId
            where a.locataireId = :locataire and u.sujet = :sujet and a.debut <= :jour and (a.fin is null or a.fin > :jour)
            order by a.debut desc""")
    List<AppartenanceOrganisationJpa> enVigueurDuSujet(@Param("locataire") UUID locataire, @Param("sujet") String sujet,
                                                       @Param("jour") LocalDate jour, Limit limite);

    @Modifying(flushAutomatically = true)
    @Query("""
            update AppartenanceOrganisationJpa a set a.fin = :fin, a.modifieLe = instant
            where a.locataireId = :locataire and a.id = :id and a.fin is null""")
    int terminer(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("fin") LocalDate fin);

    @Modifying(flushAutomatically = true)
    @Query("""
            update AppartenanceOrganisationJpa a set a.donneurOrdre = :donneurOrdre, a.partenaireId = :partenaire, a.modifieLe = instant
            where a.locataireId = :locataire and a.id = :id and a.fin is null""")
    int corriger(@Param("locataire") UUID locataire, @Param("id") UUID id, @Param("donneurOrdre") boolean donneurOrdre,
                 @Param("partenaire") UUID partenaire);

    @Modifying(flushAutomatically = true)
    @Query("delete from AppartenanceOrganisationJpa a where a.locataireId = :locataire and a.id = :id and a.fin is null")
    int retirer(@Param("locataire") UUID locataire, @Param("id") UUID id);
}
