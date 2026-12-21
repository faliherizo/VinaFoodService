package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.FournisseurLocataireEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa.LocataireJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Fournisseurs d'identité du registre (ADR 0036), en portée plateforme posée par l'adaptateur (ADR 0011). */
public interface FournisseurIdentiteDepot extends Repository<LocataireJpa, UUID> {

    @Query("select l.fournisseur.document from LocataireJpa l where l.id = :id and l.fournisseur.document is not null")
    Optional<String> document(@Param("id") UUID id);

    /** 0 ligne si le tenant n'est pas inscrit. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update LocataireJpa l set l.fournisseur.document = :document, l.modifieLe = instant where l.id = :id")
    int enregistrer(@Param("id") UUID id, @Param("document") String document);

    /** Tenant suspendu compris : l'émetteur dit seulement de quel tenant vient le jeton, le contrôle du tenant actif le refuse ensuite. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.FournisseurLocataireEnregistrement(
              l.id, l.profil.code, l.profil.nom, l.fournisseur.document)
            from LocataireJpa l where l.fournisseur.emetteur = :emetteur and l.fournisseur.estActif = true""")
    Optional<FournisseurLocataireEnregistrement> actifParEmetteur(@Param("emetteur") String emetteur);

    @Query("""
            select new ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.FournisseurLocataireEnregistrement(
              l.id, l.profil.code, l.profil.nom, l.fournisseur.document)
            from LocataireJpa l where l.profil.code = :code and l.motifSuspension is null and l.fournisseur.estActif = true""")
    Optional<FournisseurLocataireEnregistrement> ouverteParCode(@Param("code") String code);

    /** Liste publique (MT-12 b) : organisations actives, à fournisseur actif, rendues visibles par l'éditeur ; code et nom seulement. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue(l.profil.code, l.profil.nom)
            from LocataireJpa l
            where l.motifSuspension is null and l.fournisseur.estActif = true and l.fournisseur.estVisible = true
            order by l.profil.nom, l.profil.code""")
    List<OrganisationListeeVue> visibles(Limit limite);
}
