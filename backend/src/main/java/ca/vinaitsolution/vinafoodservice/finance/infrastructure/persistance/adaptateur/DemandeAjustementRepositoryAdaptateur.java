package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.DemandeAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.LigneDejaDemandee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Justification;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.ControlePrixPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.ControlePrixSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Demandes de crédit ou de charge (Hibernate, requêtes natives ; ADR 0009) dans la portée du tenant : en-tête et lignes insérés à la
 * préparation (lignes en ajout seul), suivi mis à jour sur la version lue (ADR 0040) ; 0 ligne écrite ⇒ la révision courante nomme
 * son auteur. Une ligne déjà en cours dans une autre demande viole l'index unique partiel : refus métier (ADR 0169) ; un refus du
 * fournisseur libère les lignes.
 */
@Repository
public class DemandeAjustementRepositoryAdaptateur implements DemandeAjustementRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DemandeAjustementRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(DemandeAjustement demande) {
        portee.appliquer(demande.locataire());
        DemandeAjustement.Entete entete = demande.entete();
        Revision revision = demande.revision();
        entites.createNativeQuery(ControlePrixSql.INSERTION_DEMANDE).setParameter("locataire", demande.locataire().valeur())
                .setParameter("id", demande.id().valeur()).setParameter("numero", entete.numero().valeur())
                .setParameter("nature", entete.nature().name()).setParameter("facture", entete.origine().facture().valeur())
                .setParameter("fournisseur", entete.origine().fournisseur().valeur()).setParameter("site", entete.origine().site().valeur())
                .setParameter("devise", entete.devise().code()).setParameter("montant", demande.montant())
                .setParameter("motif", demande.contenu().motif().valeur()).setParameter("etat", demande.etat().name())
                .setParameter("version", revision.version().numero()).setParameter("par", demande.contenu().preparation().par().sujet())
                .setParameter("le", demande.contenu().preparation().le()).executeUpdate();
        List<LigneAjustement> lignes = demande.contenu().lignes();
        try {
            IntStream.range(0, lignes.size()).forEach(rang -> inserer(demande, rang + 1, lignes.get(rang)));
        } catch (RuntimeException refus) {
            throw ViolationUnicite.traduire(refus, LigneDejaDemandee::new);
        }
    }

    private void inserer(DemandeAjustement demande, int rang, LigneAjustement ligne) {
        entites.createNativeQuery(ControlePrixSql.INSERTION_LIGNE_AJUSTEMENT).setParameter("locataire", demande.locataire().valeur())
                .setParameter("demande", demande.id().valeur()).setParameter("rang", rang).setParameter("denree", ligne.denree().valeur())
                .setParameter("designation", ligne.designation()).setParameter("ecart", ligne.ecart())
                .setParameter("prixConvenu", ligne.facteurs().prix().convenu()).setParameter("source", ligne.facteurs().prix().source().name())
                .setParameter("prixFacture", ligne.facteurs().prix().facture())
                .setParameter("quantiteFacturee", ligne.facteurs().quantites().facturee())
                .setParameter("quantiteRecue", ligne.facteurs().quantites().recue()).setParameter("ecartPrix", ligne.facteurs().ecartPrix())
                .setParameter("ecartQuantite", ligne.facteurs().ecartQuantite())
                .setParameter("facture", demande.entete().origine().facture().valeur()).executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DemandeAjustement> charger(LocataireId locataire, DemandeId demande) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(ControlePrixSql.DEMANDE).setParameter("locataire", locataire.valeur())
                .setParameter("id", demande.valeur()).getResultList();
        if (entetes.isEmpty()) {
            return Optional.empty();
        }
        List<?> lignes = entites.createNativeQuery(ControlePrixSql.LIGNES_AJUSTEMENT).setParameter("locataire", locataire.valeur())
                .setParameter("demande", demande.valeur()).getResultList();
        return Optional.of(ControlePrixPersistanceMappeur.demande(locataire, (Object[]) entetes.getFirst(),
                lignes.stream().map(Object[].class::cast).toList()));
    }

    @Override
    @Transactional
    public void enregistrer(DemandeAjustement demande, VersionAgregat versionLue) {
        portee.appliquer(demande.locataire());
        DemandeAjustement.Suivi suivi = demande.suivi();
        Optional<Acte> reponse = suivi.reponse().map(ReponseFournisseur::acte);
        int ecrites = entites.createNativeQuery(ControlePrixSql.MISE_A_JOUR_DEMANDE).setParameter("etat", demande.etat().name())
                .setParameter("version", suivi.revision().version().numero())
                .setParameter("par", suivi.revision().auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", suivi.revision().le())
                .setParameter("emisePar", sujet(suivi.emission())).setParameter("emiseLe", suivi.emission().map(Acte::le).orElse(null))
                .setParameter("reponsePar", sujet(reponse)).setParameter("reponseLe", reponse.map(Acte::le).orElse(null))
                .setParameter("reponseCanal", suivi.reponse().map(fait -> fait.canal().name()).orElse(null))
                .setParameter("motifRefus", suivi.reponse().flatMap(ReponseFournisseur::motifRefus).map(Justification::valeur).orElse(null))
                .setParameter("regleePar", sujet(suivi.reglement())).setParameter("regleeLe", suivi.reglement().map(Acte::le).orElse(null))
                .setParameter("locataire", demande.locataire().valeur()).setParameter("id", demande.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(demande.locataire(), demande.id()).map(DemandeAjustement::revision).orElse(demande.revision()).concurrente();
        }
        if (demande.etat() == EtatAjustement.REFUSEE) {
            entites.createNativeQuery(ControlePrixSql.LIBERATION_LIGNES).setParameter("locataire", demande.locataire().valeur())
                    .setParameter("demande", demande.id().valeur()).executeUpdate();
        }
    }

    private static String sujet(Optional<Acte> acte) {
        return acte.map(fait -> fait.par().sujet()).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<DenreeId> denreesDemandees(LocataireId locataire, FactureId facture) {
        portee.appliquer(locataire);
        List<?> denrees = entites.createNativeQuery(ControlePrixSql.DENREES_DEMANDEES).setParameter("locataire", locataire.valeur())
                .setParameter("facture", facture.valeur()).getResultList();
        return denrees.stream().map(UUID.class::cast).map(DenreeId::new).collect(Collectors.toSet());
    }
}
