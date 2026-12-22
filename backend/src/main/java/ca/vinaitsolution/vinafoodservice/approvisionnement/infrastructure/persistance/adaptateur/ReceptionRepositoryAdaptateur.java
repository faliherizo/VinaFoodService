package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.ConstatReceptionDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.LigneCommandeDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.ReceptionDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.RemboursementDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.enregistrement.ReceptionEnregistrement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ReceptionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA et HQL (ADR 0009, 0189) dans la portée du tenant : en-tête de la réception sur la version lue, constats, demande de remboursement
 * et retours en ajout seul (ADR 0130). La demande porte l'identifiant de sa réception (une au plus par réception). Le suivi n'est écrit
 * que par une mise à jour HQL qui ne cite que les colonnes que le rôle applicatif peut modifier.
 */
@Repository
public class ReceptionRepositoryAdaptateur implements ReceptionRepository {

    /** Suivi de la réception sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    private static final String MISE_A_JOUR_RECEPTION = """
            update ReceptionJpa r set r.etat = :etat, r.version = :version, r.modifiePar = :par, r.modifieLe = :le,
            r.attesteePar = :attesteePar, r.attesteeLe = :attesteeLe
            where r.locataireId = :locataire and r.id = :id and r.version = :versionLue
            """;

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts de la réception, de ses constats, de sa demande de remboursement et des lignes de sa commande (articles attendus). */
    public record Depots(ReceptionDepot receptions, ConstatReceptionDepot constats, RemboursementDepot remboursements,
                         LigneCommandeDepot lignes) {
    }

    public ReceptionRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Reception reception) {
        portee.appliquer(reception.locataire());
        ReceptionJpa entete = ReceptionPersistanceMappeur.entite(reception);
        entites.persist(entete);
        entites.flush();
        // Le suivi s'écrit en HQL : une entité restée en session y serait périmée.
        entites.detach(entete);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reception> charger(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        return depots.receptions().deLaCommande(locataire.valeur(), commande.valeur()).map(entete -> reception(locataire, commande, entete));
    }

    private Reception reception(LocataireId locataire, CommandeId commande, ReceptionEnregistrement entete) {
        ReceptionJpa ligne = entete.reception();
        List<ArticleAttendu> articles = depots.lignes()
                .findByLocataireIdAndCommandeIdAndCommandeeGreaterThanOrderByDenreeNomAscDenreeIdAsc(locataire.valeur(), commande.valeur(),
                        BigDecimal.ZERO).stream().map(ReceptionPersistanceMappeur::article).toList();
        List<ConstatSaisi> constats = depots.constats().derniers(locataire.valeur(), ligne.id()).stream()
                .map(ReceptionPersistanceMappeur::constat).toList();
        Reception.Origine origine = new Reception.Origine(commande, new NumeroCommandeFournisseur(entete.numero()),
                new SiteId(entete.siteId()), new FournisseurId(entete.fournisseurId()));
        Reception.Bon bon = new Reception.Bon(new BonLivraison(ligne.bon().numero()), ligne.bon().livreLe());
        Acte commencee = new Acte(new Acteur(ligne.commenceePar()), ligne.commenceeLe());
        Revision revision = new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe());
        Optional<Acte> attestee = Optional.ofNullable(ligne.attesteePar()).map(par -> new Acte(new Acteur(par), ligne.attesteeLe()));
        return new Reception(new ReceptionId(ligne.id()), locataire, new Reception.Entete(origine, bon, articles, commencee),
                new Reception.Suivi(EtatReception.valueOf(ligne.etat()), revision, attestee, constats));
    }

    @Override
    @Transactional
    public void enregistrer(Reception reception, VersionAgregat versionLue) {
        portee.appliquer(reception.locataire());
        // Le suivi passe d'abord sur la version lue (refus concurrent) en restant en cours, puis les constats s'ajoutent, et
        // l'attestation vient en dernier : le déclencheur refuse tout constat d'une réception attestée.
        if (ecrireSuivi(reception, versionLue, EtatReception.EN_COURS, Optional.empty()) == 0) {
            entites.clear();
            throw charger(reception.locataire(), reception.entete().origine().commande()).map(Reception::revision)
                    .orElse(reception.revision()).concurrente();
        }
        ajouterConstats(reception);
        entites.flush();
        reception.nouvelleAttestation().ifPresent(attestation -> {
            ecrireSuivi(reception, reception.revision().version(), EtatReception.ATTESTEE, Optional.of(attestation.par()));
            attestation.demande().ifPresent(demande -> ajouterDemande(reception, attestation, demande));
        });
        // Une entité lue plus tôt dans la transaction serait périmée : la relecture doit voir la base.
        entites.flush();
        entites.clear();
    }

    private int ecrireSuivi(Reception reception, VersionAgregat versionLue, EtatReception etat, Optional<Acte> attestee) {
        Revision revision = reception.revision();
        return entites.createQuery(MISE_A_JOUR_RECEPTION).setParameter("etat", etat.name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow())
                .setParameter("le", revision.le()).setParameter("attesteePar", attestee.map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("attesteeLe", attestee.map(Acte::le).orElse(null))
                .setParameter("locataire", reception.locataire().valeur()).setParameter("id", reception.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
    }

    /**
     * Chaque constat prend le rang suivant de sa denrée (journal en ajout seul). Le suivi vient d'être écrit sur la version lue : il
     * tient le verrou de la réception, aucune autre écriture ne peut prendre un rang entre la lecture du maximum et l'insertion.
     */
    private void ajouterConstats(Reception reception) {
        Map<UUID, Integer> rangs = new HashMap<>();
        for (ConstatSaisi saisi : reception.nouveauxConstats()) {
            UUID denree = saisi.denree().valeur();
            int rang = rangs.computeIfAbsent(denree, cle -> depots.constats().rangMaximal(reception.locataire().valeur(),
                    reception.id().valeur(), cle)) + 1;
            rangs.put(denree, rang);
            entites.persist(ReceptionPersistanceMappeur.entite(reception, saisi, rang));
        }
    }

    /** La demande, puis ses retours : l'ordre d'insertion suit celui des appels (clé étrangère des retours). */
    private void ajouterDemande(Reception reception, Attestation attestation, DemandeRemboursement demande) {
        entites.persist(ReceptionPersistanceMappeur.entite(reception, attestation, demande));
        demande.retours().forEach(retour -> entites.persist(ReceptionPersistanceMappeur.entite(reception, retour)));
    }
}
