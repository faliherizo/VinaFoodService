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
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.RegleCompositionDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleCompositionJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.sql.MenuSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
        ecriture(MenuSql.INSERTION_REGLE, regle).executeUpdate();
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
        if (ecriture(MenuSql.MISE_A_JOUR_REGLE, regle).setParameter("versionLue", versionLue.numero()).executeUpdate() == 0) {
            entites.clear();
            throw charger(regle.locataire(), regle.id()).orElse(regle).revision().concurrente();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegleAppliquee> actives(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEstActiveTrue(locataire.valeur()).stream().map(RegleCompositionRepositoryAdaptateur::regle)
                .map(RegleComposition::appliquee).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegleVue> regles(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdOrderByStrategieAscIdAsc(locataire.valeur()).stream().map(RegleCompositionRepositoryAdaptateur::regle)
                .map(regle -> new RegleVue(regle.id().valeur(), regle.definition().strategie().valeur(), regle.definition().parametres(),
                        regle.definition().severite(), regle.definition().estActive(), regle.revision().version().numero()))
                .toList();
    }

    private Query ecriture(String sql, RegleComposition regle) {
        RegleComposition.Definition definition = regle.definition();
        ParametresRegle parametres = definition.parametres();
        Revision revision = regle.revision();
        return entites.createNativeQuery(sql).setParameter("locataire", regle.locataire().valeur())
                .setParameter("id", regle.id().valeur()).setParameter("strategie", definition.strategie().valeur())
                .setParameter("familles", MenuSql.tableau(parametres.familles().stream().map(FamilleId::valeur).sorted().toList()))
                .setParameter("premieres", MenuSql.tableau(parametres.accords().stream().map(accord -> accord.premiere().valeur()).toList()))
                .setParameter("secondes", MenuSql.tableau(parametres.accords().stream().map(accord -> accord.seconde().valeur()).toList()))
                .setParameter("seuil", parametres.seuil().map(String::valueOf).orElse(null))
                .setParameter("typesRepas", MenuSql.tableau(parametres.typesRepas().stream().map(TypeRepasId::valeur).sorted().toList()))
                .setParameter("typesPlat", MenuSql.tableau(parametres.typesPlat().stream().map(TypePlatId::valeur).sorted().toList()))
                .setParameter("severite", definition.severite().name()).setParameter("estActive", definition.estActive())
                .setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le());
    }

    static RegleComposition regle(RegleCompositionJpa ligne) {
        RegleCompositionJpa.Definition definition = ligne.definition();
        RegleCompositionJpa.Parametres parametres = ligne.parametres();
        List<Accord> accords = IntStream.range(0, parametres.accordsPremiere().size())
                .mapToObj(rang -> new Accord(new FamilleId(parametres.accordsPremiere().get(rang)),
                        new FamilleId(parametres.accordsSeconde().get(rang)))).toList();
        ParametresRegle domaine = new ParametresRegle(parametres.familles().stream().map(FamilleId::new).collect(Collectors.toSet()),
                accords, parametres.seuil(), parametres.typesRepas().stream().map(TypeRepasId::new).collect(Collectors.toSet()),
                parametres.typesPlat().stream().map(TypePlatId::new).collect(Collectors.toSet()));
        RegleCompositionJpa.Revision revision = definition.revision();
        return new RegleComposition(new RegleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new RegleComposition.Definition(new CodeStrategie(definition.strategie()), domaine, Severite.valueOf(definition.severite()),
                        definition.estActive()),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.modifiePar())), revision.modifieLe()));
    }
}
