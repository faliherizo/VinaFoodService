package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ReservationFile;
import ca.vinaitsolution.vinafoodservice.integration.application.critere.CriteresAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisResumeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EchangeRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.AvisLivraisonJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EchangeJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EnvoiBonJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur.EchangesPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Boîte d'envoi des bons, avis reçus et journal des échanges en JPA (ADR 0009), dans la portée du tenant. L'ajout d'un envoi ou d'un
 * avis déjà présent ne fait rien ({@code on conflict do nothing} en HQL) : il n'interrompt jamais la transaction de l'appelant. La réservation
 * des envois dus saute ceux qu'une autre instance tient ({@link ReservationFile}).
 */
@Repository
public class EchangesPersistanceAdaptateur implements EnvoiBonRepository, AvisLivraisonRepository, EchangeRepository, EchangeLecture {

    static final String PROGRAMMER = """
            insert into EnvoiBonJpa (locataireId, id, fournisseurId, commandeId, numeroCommande, contenu, avenant, etat, essais,
                                     prochainEssai, programmeLe)
            values (:locataire, :id, :fournisseur, :commande, :numero, :contenu, :avenant, :etat, :essais, :prochain, :programme)
            on conflict (locataireId, commandeId, avenant) do nothing""";
    /** Envoi d'un bon (commande et avenant, VF-92). */
    static final String PAR_BON = """
            select e from EnvoiBonJpa e where e.locataireId = :locataire and e.commandeId = :commande and e.avenant = :avenant""";
    /** Une seule racine verrouillée ; les lignes qu'une autre instance tient sont sautées ({@link ReservationFile}). */
    static final String DUS = """
            select e from EnvoiBonJpa e where e.locataireId = :locataire and e.etat = 'EN_ATTENTE' and e.prochainEssai <= :maintenant
            order by e.prochainEssai, e.id""";
    static final String AJOUTER_AVIS = """
            insert into AvisLivraisonJpa (locataireId, id, fournisseurId, numero, commandeId, numeroCommande, siteId, livraisonPrevue,
                                          nombreLignes, lignes, recuLe)
            values (:locataire, :id, :fournisseur, :numero, :commande, :numeroCommande, :site, :livraison, :nombre, :lignes, :recu)
            on conflict (locataireId, fournisseurId, numero) do nothing""";
    private static final String PAR_NUMERO = """
            select a from AvisLivraisonJpa a where a.locataireId = :locataire and a.fournisseurId = :fournisseur and a.numero = :numero""";
    private static final String DERNIER_PAR_COMMANDE = """
            select a from AvisLivraisonJpa a where a.locataireId = :locataire and a.commandeId = :commande
            order by a.recuLe desc, a.id desc""";
    private static final String ECHANGES = """
            from EchangeJpa e where e.locataireId = :locataire and (:tous = true or e.fournisseurId = :fournisseur)""";
    private static final String ENVOIS = "from EnvoiBonJpa e where e.locataireId = :locataire and (:tous = true or e.etat = :etat)";
    private static final String AVIS = """
            from AvisLivraisonJpa a where a.locataireId = :locataire and (:toutes = true or a.numeroCommande = :commande)
              and (:partout = true or a.siteId in :sites)""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant generateur;
    private final JsonMapper json;

    public EchangesPersistanceAdaptateur(EntityManager entites, PorteeLocataire portee, GenerateurIdentifiant generateur, JsonMapper json) {
        this.entites = entites;
        this.portee = portee;
        this.generateur = generateur;
        this.json = json;
    }

    @Override
    @Transactional
    public boolean programmer(EnvoiBon envoi) {
        portee.appliquer(envoi.locataire());
        EnvoiBon.Destination destination = envoi.destination();
        return entites.createQuery(PROGRAMMER).setParameter("locataire", envoi.locataire().valeur())
                .setParameter("id", envoi.id().valeur()).setParameter("fournisseur", destination.fournisseur().valeur())
                .setParameter("commande", destination.commande()).setParameter("numero", destination.numeroCommande())
                .setParameter("contenu", destination.contenu()).setParameter("avenant", destination.avenant())
                .setParameter("etat", envoi.suivi().etat().name())
                .setParameter("essais", envoi.suivi().essais()).setParameter("prochain", envoi.suivi().prochainEssai().orElseThrow())
                .setParameter("programme", envoi.suivi().programmeLe()).executeUpdate() == 1;
    }

    @Override
    @Transactional
    public List<EnvoiBon> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite) {
        portee.appliquer(locataire);
        List<EnvoiBonJpa> dus = entites.createQuery(DUS, EnvoiBonJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("maintenant", maintenant).setMaxResults(limite).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint(ReservationFile.DELAI_VERROU, ReservationFile.SAUTER_TENUES).getResultList();
        dus.forEach(du -> du.suivre(new EnvoiBonJpa.Suivi(du.suivi().etat(), du.suivi().essais(), maintenant.plus(bail),
                du.suivi().dernierCode(), du.suivi().envoyeLe())));
        entites.flush();
        return dus.stream().map(EchangesPersistanceMappeur::envoi).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EnvoiBon> charger(LocataireId locataire, EnvoiBonId envoi) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(EnvoiBonJpa.class, new EnvoiBonJpa.Cle(locataire.valeur(), envoi.valeur())))
                .map(EchangesPersistanceMappeur::envoi);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EnvoiBon> charger(LocataireId locataire, ReferenceBon bon) {
        portee.appliquer(locataire);
        return entites.createQuery(PAR_BON, EnvoiBonJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("commande", bon.commande()).setParameter("avenant", bon.avenant()).getResultStream().findFirst()
                .map(EchangesPersistanceMappeur::envoi);
    }

    @Override
    @Transactional
    public void enregistrer(EnvoiBon envoi) {
        portee.appliquer(envoi.locataire());
        entites.find(EnvoiBonJpa.class, new EnvoiBonJpa.Cle(envoi.locataire().valeur(), envoi.id().valeur()))
                .suivre(EchangesPersistanceMappeur.suivi(envoi.suivi()));
        entites.flush();
    }

    @Override
    @Transactional
    public boolean ajouter(AvisLivraison avis) {
        portee.appliquer(avis.locataire());
        AvisLivraison.Rattachement rattachement = avis.rattachement();
        return entites.createQuery(AJOUTER_AVIS).setParameter("locataire", avis.locataire().valeur())
                .setParameter("id", avis.id().valeur()).setParameter("fournisseur", rattachement.fournisseur().valeur())
                .setParameter("numero", avis.contenu().numero().valeur()).setParameter("commande", rattachement.commande())
                .setParameter("numeroCommande", avis.contenu().numeroCommande()).setParameter("site", rattachement.site())
                .setParameter("livraison", avis.contenu().livraisonPrevue().orElse(null))
                .setParameter("nombre", avis.contenu().lignes().size())
                .setParameter("lignes", EchangesPersistanceMappeur.lignes(avis.contenu().lignes(), json))
                .setParameter("recu", avis.recuLe()).executeUpdate() == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AvisLivraison> charger(LocataireId locataire, AvisLivraisonId avis) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(AvisLivraisonJpa.class, new EnvoiBonJpa.Cle(locataire.valeur(), avis.valeur())))
                .map(jpa -> EchangesPersistanceMappeur.avis(jpa, json));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AvisLivraison> parNumero(LocataireId locataire, FournisseurId fournisseur, NumeroAvis numero) {
        portee.appliquer(locataire);
        return entites.createQuery(PAR_NUMERO, AvisLivraisonJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", fournisseur.valeur()).setParameter("numero", numero.valeur()).getResultStream().findFirst()
                .map(jpa -> EchangesPersistanceMappeur.avis(jpa, json));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AvisLivraison> dernierPourCommande(LocataireId locataire, CommandeRattachee commande) {
        portee.appliquer(locataire);
        return entites.createQuery(DERNIER_PAR_COMMANDE, AvisLivraisonJpa.class).setParameter("locataire", locataire.valeur())
                .setParameter("commande", commande.valeur()).setMaxResults(1).getResultStream().findFirst()
                .map(jpa -> EchangesPersistanceMappeur.avis(jpa, json));
    }

    @Override
    @Transactional
    public void consigner(LocataireId locataire, Echange echange) {
        portee.appliquer(locataire);
        entites.persist(new EchangeJpa(new EnvoiBonJpa.Cle(locataire.valeur(), generateur.nouveau()), new EchangeJpa.Nature(
                echange.fournisseur().valeur(), echange.nature().type().name(), echange.nature().resultat().name(), echange.nature().le(),
                echange.nature().duree().toMillis()), new EchangeJpa.Resume(echange.resume().volume(), echange.resume().quarantaine(),
                echange.resume().code().orElse(null), echange.resume().reference().orElse(null))));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EchangeVue> echanges(LocataireId locataire, Optional<FournisseurId> fournisseur, Pagination pagination) {
        portee.appliquer(locataire);
        UUID filtre = fournisseur.map(FournisseurId::valeur).orElse(locataire.valeur());
        List<EchangeJpa> page = lier(entites.createQuery("select e " + ECHANGES + " order by e.le desc, e.id", EchangeJpa.class),
                locataire).setParameter("tous", fournisseur.isEmpty()).setParameter("fournisseur", filtre)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        long total = lier(entites.createQuery("select count(e) " + ECHANGES, Long.class), locataire).setParameter("tous",
                fournisseur.isEmpty()).setParameter("fournisseur", filtre).getSingleResult();
        return new Page<>(page.stream().map(EchangesPersistanceAdaptateur::echange).toList(), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EnvoiBonVue> envois(LocataireId locataire, Optional<EtatEnvoi> etat, Pagination pagination) {
        portee.appliquer(locataire);
        String filtre = etat.map(EtatEnvoi::name).orElse("");
        List<EnvoiBonJpa> page = lier(entites.createQuery("select e " + ENVOIS + " order by e.programmeLe desc, e.id", EnvoiBonJpa.class),
                locataire).setParameter("tous", etat.isEmpty()).setParameter("etat", filtre).setFirstResult(pagination.decalage())
                .setMaxResults(pagination.taille()).getResultList();
        long total = lier(entites.createQuery("select count(e) " + ENVOIS, Long.class), locataire).setParameter("tous", etat.isEmpty())
                .setParameter("etat", filtre).getSingleResult();
        return new Page<>(page.stream().map(EchangesPersistanceAdaptateur::envoi).toList(), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AvisResumeVue> avis(LocataireId locataire, CriteresAvis criteres, Pagination pagination) {
        portee.appliquer(locataire);
        if (criteres.sites().filter(Set::isEmpty).isPresent()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        List<AvisLivraisonJpa> page = filtrer(entites.createQuery("select a " + AVIS + " order by a.recuLe desc, a.id",
                AvisLivraisonJpa.class), locataire, criteres).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille())
                .getResultList();
        long total = filtrer(entites.createQuery("select count(a) " + AVIS, Long.class), locataire, criteres).getSingleResult();
        return new Page<>(page.stream().map(EchangesPersistanceAdaptateur::avis).toList(), pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> lier(TypedQuery<T> requete, LocataireId locataire) {
        return requete.setParameter("locataire", locataire.valeur());
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, CriteresAvis criteres) {
        return lier(requete, locataire).setParameter("toutes", criteres.numeroCommande().isEmpty())
                .setParameter("commande", criteres.numeroCommande().orElse("")).setParameter("partout", criteres.sites().isEmpty())
                .setParameter("sites", criteres.sites().orElse(Set.of(locataire.valeur())));
    }

    private static EchangeVue echange(EchangeJpa jpa) {
        EchangeJpa.Nature nature = jpa.nature();
        EchangeJpa.Resume resume = jpa.resume();
        return new EchangeVue(jpa.cle().id(), nature.fournisseurId(), nature.type(), nature.resultat(), nature.le(), nature.dureeMs(),
                resume.volume(), resume.quarantaine(), Optional.ofNullable(resume.code()), Optional.ofNullable(resume.reference()));
    }

    private static EnvoiBonVue envoi(EnvoiBonJpa jpa) {
        EnvoiBonJpa.Destination destination = jpa.destination();
        EnvoiBonJpa.Suivi suivi = jpa.suivi();
        return new EnvoiBonVue(jpa.cle().id(), destination.fournisseurId(), destination.commandeId(), destination.numeroCommande(),
                new EnvoiBonVue.Suivi(suivi.etat(), suivi.essais(), Optional.ofNullable(suivi.prochainEssai()),
                        Optional.ofNullable(suivi.dernierCode()), destination.programmeLe(), Optional.ofNullable(suivi.envoyeLe())));
    }

    private static AvisResumeVue avis(AvisLivraisonJpa jpa) {
        AvisLivraisonJpa.Rattachement rattachement = jpa.rattachement();
        return new AvisResumeVue(jpa.cle().id(), jpa.contenu().numero(), rattachement.fournisseurId(), new AvisResumeVue.Commande(
                rattachement.commandeId(), rattachement.numeroCommande(), rattachement.siteId()), jpa.recuLe(), jpa.contenu().nombreLignes());
    }
}
