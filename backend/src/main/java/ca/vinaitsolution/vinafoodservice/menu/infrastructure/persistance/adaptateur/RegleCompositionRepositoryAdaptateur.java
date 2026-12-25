package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RegleCompositionDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleCompositionJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.ReglePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Règles de composition (ADR 0119) : insertion à la création, mise à jour conditionnelle sur la version lue (ADR 0040) ; 0 ligne
 * écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class RegleCompositionRepositoryAdaptateur implements RegleCompositionRepository, ReglesLecture {

    private static final String USAGE_VERROU = "menu.regle_composition";

    private final RegleCompositionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final VerrouTransactionnel verrou;

    public RegleCompositionRepositoryAdaptateur(RegleCompositionDepot depot, EntityManager entites, PorteeLocataire portee,
                                                VerrouTransactionnel verrou) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.verrou = verrou;
    }

    @Override
    @Transactional
    public void ajouter(RegleComposition regle) {
        portee.appliquer(regle.locataire());
        // Verrou applicatif de transaction par tenant (libéré à la fin de la transaction) : le compte et l'insertion qui suivent
        // sont sérialisés entre créations simultanées, sinon deux 30e règles passeraient le plafond (READ COMMITTED).
        verrou.prendre(CleVerrou.duTenant(USAGE_VERROU, regle.locataire()));
        if (depot.countByLocataireId(regle.locataire().valeur()) >= RegleComposition.PLAFOND) {
            throw new PlafondReglesAtteint();
        }
        entites.persist(enregistrement(regle));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegleComposition> charger(LocataireId locataire, RegleId regle) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), regle.valeur()).map(RegleCompositionRepositoryAdaptateur::regle);
    }

    @Override
    @Transactional
    public void enregistrer(RegleComposition regle, VersionAgregat versionLue) {
        portee.appliquer(regle.locataire());
        if (depot.mettreAJour(enregistrement(regle), versionLue.numero()) == 0) {
            throw charger(regle.locataire(), regle.id()).orElse(regle).revision().concurrente();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegleFigee> enVigueur(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEstActiveTrue(locataire.valeur()).stream().map(RegleCompositionRepositoryAdaptateur::regle)
                .map(RegleComposition::figee).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegleVue> regles(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdOrderByStrategieAscIdAsc(locataire.valeur()).stream().map(RegleCompositionRepositoryAdaptateur::regle)
                .map(regle -> new RegleVue(regle.id().valeur(), regle.definition().strategie().valeur(), regle.definition().parametres(),
                        regle.definition().severite(), regle.definition().estActive(), regle.revision().version().numero(),
                        regle.definition().portee().map(TypeSiteId::valeur)))
                .toList();
    }

    private static RegleCompositionJpa enregistrement(RegleComposition regle) {
        RegleComposition.Definition definition = regle.definition();
        Revision revision = regle.revision();
        return new RegleCompositionJpa(new RegleCompositionJpa.Cle(regle.locataire().valeur(), regle.id().valeur()),
                new RegleCompositionJpa.Definition(definition.strategie().valeur(), definition.severite().name(), definition.estActive(),
                        definition.portee().map(TypeSiteId::valeur), new RegleCompositionJpa.Revision(revision.version().numero(),
                        revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le())),
                ReglePersistanceMappeur.colonnes(definition.parametres()));
    }

    static RegleComposition regle(RegleCompositionJpa ligne) {
        RegleCompositionJpa.Definition definition = ligne.definition();
        RegleCompositionJpa.Revision revision = definition.revision();
        return new RegleComposition(new RegleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new RegleComposition.Definition(new CodeStrategie(definition.strategie()), ReglePersistanceMappeur.parametres(ligne.parametres()),
                        Severite.valueOf(definition.severite()), definition.estActive(), definition.typeSiteId().map(TypeSiteId::new)),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.modifiePar())), revision.modifieLe()));
    }
}
