package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ReceptionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.sql.ReceptionSql;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Hibernate (ADR 0009, requêtes natives) dans la portée du tenant : en-tête de la réception sur la version lue, constats, demande de
 * remboursement et retours en ajout seul (ADR 0130). La demande porte l'identifiant de sa réception (une au plus par réception).
 */
@Repository
public class ReceptionRepositoryAdaptateur implements ReceptionRepository {

    private static final String LOCATAIRE = "locataire";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ReceptionRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Reception reception) {
        portee.appliquer(reception.locataire());
        Reception.Entete entete = reception.entete();
        entites.createNativeQuery(ReceptionSql.INSERTION_RECEPTION).setParameter(LOCATAIRE, reception.locataire().valeur())
                .setParameter("id", reception.id().valeur()).setParameter("commande", entete.origine().commande().valeur())
                .setParameter("bon", entete.bon().numero().numero()).setParameter("livreLe", entete.bon().livreLe())
                .setParameter("etat", reception.etat().name()).setParameter("version", reception.revision().version().numero())
                .setParameter("par", entete.commencee().par().sujet()).setParameter("le", entete.commencee().le()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reception> charger(LocataireId locataire, CommandeId commande) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ReceptionSql.RECEPTION).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("commande", commande.valeur()).getResultList();
        return entetes.stream().findFirst().map(ligne -> reception(locataire, commande, (Object[]) ligne));
    }

    private Reception reception(LocataireId locataire, CommandeId commande, Object[] colonnes) {
        UUID id = (UUID) colonnes[0];
        List<ArticleAttendu> articles = entites.createNativeQuery(ReceptionSql.ARTICLES).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("commande", commande.valeur()).getResultList().stream()
                .map(ligne -> ReceptionPersistanceMappeur.article((Object[]) ligne)).toList();
        List<ConstatSaisi> constats = entites.createNativeQuery(ReceptionSql.DERNIERS_CONSTATS).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("reception", id).getResultList().stream()
                .map(ligne -> ReceptionPersistanceMappeur.constat((Object[]) ligne)).toList();
        Reception.Origine origine = new Reception.Origine(commande, new NumeroCommandeFournisseur((String) colonnes[11]),
                new SiteId((UUID) colonnes[12]), new FournisseurId((UUID) colonnes[13]));
        Reception.Bon bon = new Reception.Bon(new BonLivraison((String) colonnes[1]),
                ReceptionPersistanceMappeur.jour(colonnes[2]));
        Acte commencee = new Acte(new Acteur((String) colonnes[5]), ReceptionPersistanceMappeur.instant(colonnes[6]));
        Revision revision = new Revision(new VersionAgregat(((Number) colonnes[4]).longValue()), Optional.of(new Acteur((String) colonnes[7])),
                ReceptionPersistanceMappeur.instant(colonnes[8]));
        Optional<Acte> attestee = Optional.ofNullable((String) colonnes[9])
                .map(par -> new Acte(new Acteur(par), ReceptionPersistanceMappeur.instant(colonnes[10])));
        return new Reception(new ReceptionId(id), locataire, new Reception.Entete(origine, bon, articles, commencee),
                new Reception.Suivi(EtatReception.valueOf((String) colonnes[3]), revision, attestee, constats));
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
        reception.nouveauxConstats().forEach(constat -> ajouterConstat(reception, constat));
        reception.nouvelleAttestation().ifPresent(attestation -> {
            ecrireSuivi(reception, reception.revision().version(), EtatReception.ATTESTEE, Optional.of(attestation.par()));
            attestation.demande().ifPresent(demande -> ajouterDemande(reception, attestation, demande));
        });
    }

    private int ecrireSuivi(Reception reception, VersionAgregat versionLue, EtatReception etat, Optional<Acte> attestee) {
        Revision revision = reception.revision();
        return entites.createNativeQuery(ReceptionSql.MISE_A_JOUR_RECEPTION).setParameter("etat", etat.name())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow())
                .setParameter("le", revision.le()).setParameter("attesteePar", attestee.map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("attesteeLe", attestee.map(Acte::le).orElse(null))
                .setParameter(LOCATAIRE, reception.locataire().valeur()).setParameter("id", reception.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
    }

    private void ajouterConstat(Reception reception, ConstatSaisi saisi) {
        ConstatArticle constat = saisi.constat();
        Optional<Substitution> substitution = constat.substitution();
        entites.createNativeQuery(ReceptionSql.INSERTION_CONSTAT).setParameter(LOCATAIRE, reception.locataire().valeur())
                .setParameter("reception", reception.id().valeur()).setParameter("denree", saisi.denree().valeur())
                .setParameter("livree", constat.livree().valeur()).setParameter("retournee", constat.retournee())
                .setParameter("motif", constat.retour().map(retour -> retour.motif().valeur()).orElse(null))
                .setParameter("substitution", substitution.map(Substitution::description).orElse(null))
                .setParameter("prixSubstitution", substitution.flatMap(Substitution::prix).orElse(null))
                .setParameter("acceptee", substitution.map(Substitution::estAcceptee).orElse(null))
                .setParameter("peremption", constat.peremption().orElse(null))
                .setParameter("lot", constat.lot().map(NumeroLotFournisseur::valeur).orElse(null)).setParameter("par", saisi.saisie().par().sujet())
                .setParameter("le", saisi.saisie().le()).executeUpdate();
    }

    private void ajouterDemande(Reception reception, Attestation attestation, DemandeRemboursement demande) {
        UUID id = reception.id().valeur();
        entites.createNativeQuery(ReceptionSql.INSERTION_DEMANDE).setParameter(LOCATAIRE, reception.locataire().valeur())
                .setParameter("id", id).setParameter("reception", id).setParameter("numero", demande.numero().valeur())
                .setParameter("montant", demande.montant()).setParameter("par", attestation.par().par().sujet())
                .setParameter("le", attestation.par().le()).executeUpdate();
        demande.retours().forEach(retour -> ajouterRetour(reception.locataire(), id, retour));
    }

    private void ajouterRetour(LocataireId locataire, UUID demande, RetourFournisseur retour) {
        MotifRetourId motif = retour.retour().motif();
        entites.createNativeQuery(ReceptionSql.INSERTION_RETOUR).setParameter(LOCATAIRE, locataire.valeur())
                .setParameter("demande", demande).setParameter("denree", retour.denree().valeur()).setParameter("nom", retour.nom())
                .setParameter("motif", motif.valeur()).setParameter("quantite", retour.retour().quantite().valeur())
                .setParameter("prix", retour.prix()).setParameter("montant", retour.montant()).executeUpdate();
    }
}
