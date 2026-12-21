package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.PhotoRecetteJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Photographies ({@code recette.photo}), toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface PhotoRecetteDepot extends Repository<PhotoRecetteJpa, PhotoRecetteJpa.Cle> {

    /** Au plus 10 lignes par recette (album borné). */
    List<PhotoRecetteJpa> findByLocataireIdAndRecetteIdOrderByRang(UUID locataireId, UUID recetteId);

    Optional<PhotoRecetteJpa> findByLocataireIdAndRecetteIdAndId(UUID locataireId, UUID recetteId, UUID id);

    /** Ajout au rang attribué par l'album : 0 ligne si un ajout concurrent a déjà pris ce rang. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into PhotoRecetteJpa (locataireId, id, recetteId, rang, texteRemplacement, typeMedia, largeur, hauteur, octets, version,
              ajouteePar, ajouteeLe, modifiePar, modifieLe)
            values (:#{#ligne.locataireId()}, :#{#ligne.id()}, :#{#ligne.recetteId()}, :#{#ligne.rang()},
              :#{#ligne.texteRemplacement()}, :#{#ligne.typeMedia()}, :#{#ligne.largeur()}, :#{#ligne.hauteur()},
              :#{#ligne.octets()}, :#{#ligne.version()}, :#{#ligne.modifiePar()}, :#{#ligne.modifieLe()},
              :#{#ligne.modifiePar()}, :#{#ligne.modifieLe()})
            on conflict (locataireId, recetteId, rang) do nothing""")
    int inserer(@Param("ligne") PhotoRecetteJpa ligne);

    /** Texte écrit sur la version lue : 0 ligne si une autre écriture l'a dépassée. Seules colonnes que le rôle peut modifier. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PhotoRecetteJpa p set p.texteRemplacement = :#{#ligne.texteRemplacement()}, p.version = :#{#ligne.version()},
              p.modifiePar = :#{#ligne.modifiePar()}, p.modifieLe = :#{#ligne.modifieLe()}
            where p.locataireId = :#{#ligne.locataireId()} and p.id = :#{#ligne.id()} and p.version = :versionLue""")
    int modifierTexte(@Param("ligne") PhotoRecetteJpa ligne, @Param("versionLue") long versionLue);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            delete from PhotoRecetteJpa p where p.locataireId = :locataire and p.id = :id""")
    void retirer(@Param("locataire") UUID locataire, @Param("id") UUID id);
}
