package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.CoutService;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.CoutsServiceRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.sql.ImputationTraiteurSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Imputation des services de traiteur en base (ADR 0176) : paramètres écrits sur la version lue (ADR 0040), forfaits remplacés en
 * bloc ; coût d'un service consigné une fois (clé = demande). Requêtes natives par l'{@link EntityManager} (ADR 0009), sous la RLS
 * du tenant.
 */
@Repository
public class ImputationTraiteurAdaptateur implements ImputationTraiteurRepository, ImputationTraiteurLecture, CoutsServiceRepository,
        CoutsServiceLecture {

    private static final String LOCATAIRE = "locataire";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ImputationTraiteurAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationTraiteur> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return ligne(ImputationTraiteurSql.PARAMETRES, locataire).map(colonnes -> new ImputationTraiteur(locataire,
                new ImputationTraiteur.Reglages(CategorieImputation.valueOf((String) colonnes[0]), forfaits(locataire).stream()
                        .map(forfait -> new ForfaitParPersonne(new TypeTraiteurId(forfait.typeTraiteurId()), forfait.montantParPersonne()))
                        .toList()), new Revision(new VersionAgregat(((Number) colonnes[1]).longValue()),
                Optional.of(new Acteur((String) colonnes[2])), (Instant) colonnes[3])));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationTraiteurVue> imputation(LocataireId locataire) {
        portee.appliquer(locataire);
        return ligne(ImputationTraiteurSql.PARAMETRES, locataire).map(colonnes -> new ImputationTraiteurVue((String) colonnes[0],
                forfaits(locataire), ((Number) colonnes[1]).longValue()));
    }

    @Override
    @Transactional
    public void enregistrer(ImputationTraiteur imputation, VersionAgregat versionLue) {
        LocataireId locataire = imputation.locataire();
        portee.appliquer(locataire);
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? ImputationTraiteurSql.INSERTION_PARAMETRES
                : ImputationTraiteurSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = imputation.revision();
        int ecrites = ecriture.setParameter(LOCATAIRE, locataire.valeur()).setParameter("categorie", imputation.reglages().categorie().name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(locataire).orElseGet(() -> ImputationTraiteur.parDefaut(locataire)).revision().concurrente();
        }
        entites.createNativeQuery(ImputationTraiteurSql.EFFACEMENT_FORFAITS).setParameter(LOCATAIRE, locataire.valeur()).executeUpdate();
        imputation.reglages().forfaits().forEach(forfait -> entites.createNativeQuery(ImputationTraiteurSql.INSERTION_FORFAIT)
                .setParameter(LOCATAIRE, locataire.valeur()).setParameter("type", forfait.type().valeur())
                .setParameter("montant", forfait.montant()).executeUpdate());
    }

    @Override
    @Transactional
    public boolean consigner(CoutService cout) {
        CoutService.Identite identite = cout.identite();
        portee.appliquer(identite.locataire());
        CoutService.Chiffrage chiffrage = cout.chiffrage();
        return entites.createNativeQuery(ImputationTraiteurSql.INSERTION_COUT).setParameter(LOCATAIRE, identite.locataire().valeur())
                .setParameter("demande", identite.demande().valeur()).setParameter("site", identite.site().valeur())
                .setParameter("sorties", chiffrage.valeurSorties()).setParameter("forfait", chiffrage.forfaitParPersonne())
                .setParameter("personnes", chiffrage.personnes()).setParameter("montant", chiffrage.montant())
                .setParameter("categorie", cout.categorie().name()).setParameter("reference", cout.reference())
                .setParameter("le", cout.etabliLe()).executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CoutServiceVue> du(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(ImputationTraiteurSql.COUT).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("demande", demande.valeur()).getResultList();
        return lignes.stream().findFirst().map(Object[].class::cast).map(colonnes -> new CoutServiceVue((String) colonnes[0],
                (String) colonnes[1], (Instant) colonnes[2], Optional.of(new CoutServiceVue.Montants((BigDecimal) colonnes[3],
                (BigDecimal) colonnes[4], ((Number) colonnes[5]).intValue(), (BigDecimal) colonnes[6]))));
    }

    private Optional<Object[]> ligne(String requete, LocataireId locataire) {
        List<?> lignes = entites.createNativeQuery(requete).setParameter(LOCATAIRE, locataire.valeur()).getResultList();
        return lignes.stream().findFirst().map(Object[].class::cast);
    }

    private List<ImputationTraiteurVue.Forfait> forfaits(LocataireId locataire) {
        List<?> lignes = entites.createNativeQuery(ImputationTraiteurSql.FORFAITS).setParameter(LOCATAIRE, locataire.valeur())
                .getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> new ImputationTraiteurVue.Forfait((UUID) colonnes[0],
                (BigDecimal) colonnes[1])).toList();
    }
}
