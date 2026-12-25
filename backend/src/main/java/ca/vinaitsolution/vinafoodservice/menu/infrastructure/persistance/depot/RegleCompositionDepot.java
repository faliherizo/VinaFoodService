package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleCompositionJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Règles de composition du tenant (au plus 30), filtrées explicitement par tenant (ADR 0009). */
public interface RegleCompositionDepot extends Repository<RegleCompositionJpa, RegleCompositionJpa.Cle> {

    Optional<RegleCompositionJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<RegleCompositionJpa> findByLocataireIdOrderByStrategieAscIdAsc(UUID locataireId);

    List<RegleCompositionJpa> findByLocataireIdAndEstActiveTrue(UUID locataireId);

    long countByLocataireId(UUID locataireId);

    /** 0 ligne si une autre écriture a dépassé la version lue (ADR 0040). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update RegleCompositionJpa r set r.strategie = :#{#regle.definition().strategie()},
              r.familles = :#{#regle.parametres().familles()}, r.accordsPremiere = :#{#regle.parametres().accordsPremiere()},
              r.accordsSeconde = :#{#regle.parametres().accordsSeconde()}, r.seuil = :#{#regle.parametres().seuil().orElse(null)},
              r.typesRepas = :#{#regle.parametres().typesRepas()}, r.typesPlat = :#{#regle.parametres().typesPlat()},
              r.severite = :#{#regle.definition().severite()}, r.estActive = :#{#regle.definition().estActive()},
              r.typeSiteId = :#{#regle.definition().typeSiteId().orElse(null)},
              r.version = :#{#regle.definition().revision().version()}, r.modifiePar = :#{#regle.definition().revision().modifiePar()},
              r.modifieLe = :#{#regle.definition().revision().modifieLe()}
            where r.locataireId = :#{#regle.locataireId()} and r.id = :#{#regle.id()} and r.version = :versionLue""")
    int mettreAJour(@Param("regle") RegleCompositionJpa regle, @Param("versionLue") long versionLue);
}
