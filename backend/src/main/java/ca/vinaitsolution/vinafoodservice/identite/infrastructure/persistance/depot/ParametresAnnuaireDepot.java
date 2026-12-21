package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresAnnuaireJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant ; aucune suppression exposée. La seule écriture porte sur la version lue. */
public interface ParametresAnnuaireDepot extends Repository<ParametresAnnuaireJpa, UUID> {

    Optional<ParametresAnnuaireJpa> findByLocataireId(UUID locataireId);

    /** Crée la ligne vide (version 0) du tenant si elle manque. */
    @Modifying(flushAutomatically = true)
    @Query("insert into ParametresAnnuaireJpa (locataireId) values (:locataire) on conflict (locataireId) do nothing")
    void initialiser(@Param("locataire") UUID locataire);

    /**
     * Écriture conditionnelle (ADR 0040) : 0 ligne si une autre écriture a changé la version lue. La session est vidée : l'appelant relit
     * la révision réellement enregistrée.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ParametresAnnuaireJpa p set p.estActif = :#{#annuaire.estActif()}, p.url = :#{#configuration.url().texte()},
              p.baseRecherche = :#{#configuration.recherche().basePersonnes().valeur()},
              p.attributIdentifiant = :#{#configuration.recherche().attributIdentifiant().valeur()},
              p.baseGroupes = :#{#configuration.recherche().baseGroupes().valeur()},
              p.compteService = :#{#configuration.compteService().valeur()}, p.certificatAutorite = :#{#configuration.autorite().pem()},
              p.version = :#{#annuaire.revision().version().numero()}, p.modifiePar = :auteur, p.modifieLe = :#{#annuaire.revision().le()}
            where p.locataireId = :#{#annuaire.locataire().valeur()} and p.version = :#{#versionLue.numero()}""")
    int configurer(@Param("annuaire") ParametresAnnuaire annuaire, @Param("configuration") ParametresAnnuaire.Configuration configuration,
                   @Param("auteur") String auteur, @Param("versionLue") VersionAgregat versionLue);
}
