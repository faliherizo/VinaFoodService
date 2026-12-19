package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ChargementComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ConnecteurComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.CorrespondanceComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EnvoiComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.LigneRejeteeComptableJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Lectures de l'écran du connecteur financier en JPA (VF-27 ; ADR 0003), dans la portée du tenant : une requête de page et une de
 * compte par liste ; le secret n'est jamais lu (il n'est pas en base), seul son nom.
 */
@Repository
public class ConnecteurComptableLectureAdaptateur implements ConnecteurComptableLecture {

    private static final String CORRESPONDANCES = """
            from CorrespondanceComptableJpa c where c.locataireId = :locataire and (:toutes = true or c.type = :type)""";
    private static final String ENVOIS = "from EnvoiComptableJpa e where e.locataireId = :locataire and (:tous = true or e.etat = :etat)";
    private static final String CHARGEMENTS = "from ChargementComptableJpa c where c.locataireId = :locataire";
    private static final String REJETS = "from LigneRejeteeComptableJpa l where l.locataireId = :locataire and l.chargementId = :chargement";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final ChargementComptableRepository chargements;

    public ConnecteurComptableLectureAdaptateur(EntityManager entites, PorteeLocataire portee, ChargementComptableRepository chargements) {
        this.entites = entites;
        this.portee = portee;
        this.chargements = chargements;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConnecteurComptableVue> connecteur(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ConnecteurComptableJpa.class, locataire.valeur()))
                .map(jpa -> vue(jpa, chargements.fraicheur(locataire)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CorrespondanceVue> correspondances(LocataireId locataire, Optional<TypeCorrespondance> type, Pagination pagination) {
        portee.appliquer(locataire);
        Function<TypedQuery<?>, TypedQuery<?>> filtre = requete -> requete.setParameter("locataire", locataire.valeur())
                .setParameter("toutes", type.isEmpty()).setParameter("type", type.map(TypeCorrespondance::name).orElse(""));
        return page(pagination, filtre, entites.createQuery("select c " + CORRESPONDANCES + " order by c.type, c.code",
                CorrespondanceComptableJpa.class), entites.createQuery("select count(c) " + CORRESPONDANCES, Long.class))
                .convertir(jpa -> new CorrespondanceVue(jpa.type(), jpa.code(), jpa.interneId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EnvoiComptableVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
        portee.appliquer(locataire);
        Function<TypedQuery<?>, TypedQuery<?>> filtre = requete -> requete.setParameter("locataire", locataire.valeur())
                .setParameter("tous", etat.isEmpty()).setParameter("etat", etat.map(EtatEnvoi::name).orElse(""));
        return page(pagination, filtre, entites.createQuery("select e " + ENVOIS + " order by e.programmeLe desc, e.id",
                EnvoiComptableJpa.class), entites.createQuery("select count(e) " + ENVOIS, Long.class))
                .convertir(ConnecteurComptableLectureAdaptateur::envoi);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChargementComptableVue> chargements(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        Function<TypedQuery<?>, TypedQuery<?>> filtre = requete -> requete.setParameter("locataire", locataire.valeur());
        return page(pagination, filtre, entites.createQuery("select c " + CHARGEMENTS + " order by c.fin desc, c.id",
                ChargementComptableJpa.class), entites.createQuery("select count(c) " + CHARGEMENTS, Long.class))
                .convertir(ConnecteurComptableLectureAdaptateur::chargement);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Page<LigneRejeteeVue>> rejets(LocataireId locataire, ChargementComptableId chargement, Pagination pagination) {
        portee.appliquer(locataire);
        if (entites.find(ChargementComptableJpa.class, new ChargementComptableJpa.Cle(locataire.valeur(), chargement.valeur())) == null) {
            return Optional.empty();
        }
        Function<TypedQuery<?>, TypedQuery<?>> filtre = requete -> requete.setParameter("locataire", locataire.valeur())
                .setParameter("chargement", chargement.valeur());
        return Optional.of(page(pagination, filtre, entites.createQuery("select l " + REJETS + " order by l.rang",
                LigneRejeteeComptableJpa.class), entites.createQuery("select count(l) " + REJETS, Long.class))
                .convertir(jpa -> new LigneRejeteeVue(jpa.rang(), Optional.ofNullable(jpa.reference()), jpa.motif())));
    }

    /** Page filtrée : la même liaison des paramètres sert la requête des éléments et celle du compte. */
    private static <T> Page<T> page(Pagination pagination, Function<TypedQuery<?>, TypedQuery<?>> filtre, TypedQuery<T> elements,
                                    TypedQuery<Long> nombre) {
        filtre.apply(elements);
        filtre.apply(nombre);
        List<T> page = elements.setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(page, pagination.page(), pagination.taille(), nombre.getSingleResult());
    }

    private static ConnecteurComptableVue vue(ConnecteurComptableJpa jpa, FraicheurComptable fraicheur) {
        ConnecteurComptableJpa.Reglage reglage = jpa.reglage();
        ConnecteurComptableJpa.Sante sante = jpa.sante();
        ConnecteurComptableJpa.Prochains prochains = jpa.prochains();
        return new ConnecteurComptableVue(new ConnecteurComptableVue.ReglageComptableVue(reglage.protocole(),
                Optional.ofNullable(reglage.adresse()), Optional.ofNullable(reglage.jeton()), Optional.ofNullable(reglage.secretReference()),
                Arrays.asList(reglage.capacites().split(",")), new ConnecteurComptableVue.CadencesVue(reglage.frequenceBudgetsHeures(),
                reglage.frequenceFacturesHeures()), reglage.actif()), new ConnecteurComptableVue.SanteComptableVue(
                Optional.ofNullable(sante.dernierSucces()), Optional.ofNullable(sante.dernierEchec()), Optional.ofNullable(sante.dernierCode()),
                sante.echecsConsecutifs(), Optional.ofNullable(sante.ouvertJusqua())), new ConnecteurComptableVue.ProchainsChargementsVue(
                Optional.ofNullable(prochains.budgets()), Optional.ofNullable(prochains.factures()),
                Optional.ofNullable(prochains.paiements())), new FraicheurComptableVue(reglage.actif(), fraicheur.dernierSucces(),
                fraicheur.dernierEchec(), fraicheur.estEnRetard()), jpa.revision().version());
    }

    private static EnvoiComptableVue envoi(EnvoiComptableJpa jpa) {
        EnvoiComptableJpa.Objet objet = jpa.objet();
        EnvoiComptableJpa.Suivi suivi = jpa.suivi();
        return new EnvoiComptableVue(jpa.cle().id(), objet.type(), objet.faitId(), objet.reference(), new EnvoiComptableVue.SuiviEnvoiVue(
                suivi.etat(), suivi.essais(), Optional.ofNullable(suivi.prochainEssai()), Optional.ofNullable(suivi.dernierCode()),
                objet.programmeLe(), Optional.ofNullable(suivi.envoyeLe())));
    }

    private static ChargementComptableVue chargement(ChargementComptableJpa jpa) {
        ChargementComptableJpa.Deroulement deroulement = jpa.deroulement();
        ChargementComptableJpa.Compteurs compteurs = jpa.compteurs();
        return new ChargementComptableVue(jpa.cle().id(), deroulement.type(), deroulement.declenchement(),
                new ChargementComptableVue.PeriodeChargementVue(deroulement.debut(), deroulement.fin(), deroulement.complet()),
                Optional.ofNullable(deroulement.echec()), new ChargementComptableVue.CompteursChargementVue(compteurs.lues(),
                compteurs.importees(), compteurs.dejaPresentes(), compteurs.rejetees()));
    }
}
