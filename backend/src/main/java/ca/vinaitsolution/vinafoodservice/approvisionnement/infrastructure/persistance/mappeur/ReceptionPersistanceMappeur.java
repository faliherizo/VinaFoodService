package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ProduitSubstitue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ArticleAttenduJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.PhotoConstatJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeRemboursement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ConstatReceptionJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.DemandeRemboursementJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.LigneCommandeJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ReceptionJpa;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.RetourJpa;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.util.Optional;
import java.util.UUID;

/** Entités JPA des réceptions ⇄ valeurs du domaine (ADR 0130, 0189). */
public final class ReceptionPersistanceMappeur {

    private ReceptionPersistanceMappeur() {
    }

    /** Ligne commandée → article attendu à la réception. */
    public static ArticleAttendu article(LigneCommandeJpa ligne) {
        return new ArticleAttendu(new DenreeId(ligne.denreeId()), ligne.denreeNom(), new UniteId(ligne.uniteId()), ligne.facteur(),
                new ArticleAttendu.Commande(ligne.commandee(), ligne.prix()));
    }

    /** Constat enregistré → constat saisi ; le numéro de lot du fournisseur (VF-55) est facultatif. */
    public static ConstatSaisi constat(ConstatReceptionJpa ligne) {
        ConstatReceptionJpa.Quantites quantites = ligne.quantites();
        ConstatReceptionJpa.Substitution produit = ligne.substitution();
        ConstatReceptionJpa.Saisie saisie = ligne.saisie();
        Optional<Retour> retour = Optional.ofNullable(quantites.motifRetourId())
                .map(motif -> new Retour(new MotifRetourId(motif), new QuantiteRecue(quantites.retournee())));
        Optional<Substitution> substitution = Optional.ofNullable(produit.description())
                .map(description -> new Substitution(description, Optional.ofNullable(produit.prix()), produit.acceptee(),
                        Optional.ofNullable(produit.produit()).map(ReceptionPersistanceMappeur::substitue)));
        ConstatArticle constat = new ConstatArticle(new QuantiteRecue(quantites.livree()), retour, substitution,
                Optional.ofNullable(saisie.peremptionLe()), Optional.ofNullable(saisie.numeroLot()).map(NumeroLotFournisseur::new),
                Optional.ofNullable(saisie.lieuId()).map(LieuStockageId::new));
        return new ConstatSaisi(new DenreeId(ligne.denreeId()), constat, new Acte(new Acteur(saisie.par()), saisie.le()));
    }

    private static ProduitSubstitue substitue(ConstatReceptionJpa.Produit produit) {
        ConstatReceptionJpa.Article article = produit.article();
        return new ProduitSubstitue(new DenreeId(produit.denreeId()), produit.nom(), new UniteId(produit.uniteId()), new ArticleId(article.id()),
                new Conditionnement(article.code(), article.format(), article.prix().facteur()), article.prix().prixConvenu());
    }

    private static ConstatReceptionJpa.Produit produit(ProduitSubstitue produit) {
        Conditionnement conditionnement = produit.conditionnement();
        return new ConstatReceptionJpa.Produit(produit.denree().valeur(), produit.nom(), produit.unite().valeur(),
                new ConstatReceptionJpa.Article(produit.article().valeur(), conditionnement.codeProduit(), conditionnement.format(),
                        new ConstatReceptionJpa.Facteur(conditionnement.facteur(), produit.prixConvenu())));
    }

    /** Retour enregistré → retour au fournisseur. */
    public static RetourFournisseur retour(RetourJpa ligne) {
        RetourJpa.Rendu rendu = ligne.rendu();
        return new RetourFournisseur(new DenreeId(ligne.denreeId()), ligne.denreeNom(), new Retour(new MotifRetourId(rendu.motifRetourId()),
                new QuantiteRecue(rendu.quantite())), rendu.prix());
    }

    /** Réception commencée → ligne à insérer. */
    public static ReceptionJpa entite(Reception reception) {
        Reception.Entete entete = reception.entete();
        return new ReceptionJpa(new ReceptionJpa.Cle(reception.locataire().valeur(), reception.id().valeur()),
                entete.origine().commande().valeur(), new ReceptionJpa.Bon(entete.bon().numero().numero(), entete.bon().livreLe(),
                        entete.rang()),
                new ReceptionJpa.Debut(reception.etat().name(), reception.revision().version().numero(), entete.commencee().par().sujet(),
                        entete.commencee().le()));
    }

    /** Constat saisi → ligne à insérer au rang donné. */
    public static ConstatReceptionJpa entite(Reception reception, ConstatSaisi saisi, int rang) {
        ConstatArticle constat = saisi.constat();
        Optional<Substitution> substitution = constat.substitution();
        return new ConstatReceptionJpa(new ConstatReceptionJpa.Cle(reception.locataire().valeur(), reception.id().valeur(),
                saisi.denree().valeur(), rang),
                new ConstatReceptionJpa.Quantites(constat.livree().valeur(), constat.retournee(),
                        constat.retour().map(retour -> retour.motif().valeur()).orElse(null)),
                new ConstatReceptionJpa.Substitution(substitution.map(Substitution::description).orElse(null),
                        substitution.flatMap(Substitution::prix).orElse(null), substitution.map(Substitution::estAcceptee).orElse(null),
                        substitution.flatMap(Substitution::produit).map(ReceptionPersistanceMappeur::produit).orElse(null)),
                new ConstatReceptionJpa.Saisie(constat.peremption().orElse(null), constat.lot().map(NumeroLotFournisseur::valeur).orElse(null),
                        constat.lieu().map(LieuStockageId::valeur).orElse(null),
                        new ConstatReceptionJpa.Acte(saisi.saisie().par().sujet(), saisi.saisie().le())));
    }

    /** Article qu'attend une réception suivante → ligne à insérer (VF-91). */
    public static ArticleAttenduJpa entite(Reception reception, ArticleAttendu article) {
        return new ArticleAttenduJpa(new ArticleAttenduJpa.Cle(reception.locataire().valeur(), reception.id().valeur(), article.denree().valeur()),
                article.commande().quantite());
    }

    /** Photo de non-conformité → ligne à insérer (VF-91). */
    public static PhotoConstatJpa entite(PhotoNonConformite photo) {
        PhotoNonConformite.Fichier fichier = photo.fichier();
        return new PhotoConstatJpa(new PhotoConstatJpa.Cle(photo.locataire().valeur(), photo.id().valeur()),
                new PhotoConstatJpa.Article(photo.reception().valeur(), photo.denree().valeur()),
                new PhotoConstatJpa.Fichier(fichier.format().typeMedia(), fichier.taille(), fichier.empreinte()),
                new PhotoConstatJpa.Depot(photo.depot().par().sujet(), photo.depot().le()));
    }

    /** Photo enregistrée → photo de non-conformité (VF-91). */
    public static PhotoNonConformite photo(PhotoConstatJpa ligne) {
        PhotoConstatJpa.Fichier fichier = ligne.fichier();
        PhotoConstatJpa.Depot depot = ligne.depot();
        return new PhotoNonConformite(new PhotoId(ligne.id()), new LocataireId(ligne.locataireId()), new ReceptionId(ligne.article().receptionId()),
                new DenreeId(ligne.article().denreeId()),
                new PhotoNonConformite.Fichier(FormatPhoto.parTypeMedia(fichier.typeMedia()), fichier.taille(), fichier.empreinte()),
                new Acte(new Acteur(depot.par()), depot.le()));
    }

    /** Demande de remboursement → ligne à insérer, identifiée par sa réception, émise à l'attestation. */
    public static DemandeRemboursementJpa entite(Reception reception, Attestation attestation, DemandeRemboursement demande) {
        UUID id = reception.id().valeur();
        return new DemandeRemboursementJpa(new DemandeRemboursementJpa.Cle(reception.locataire().valeur(), id), id,
                new DemandeRemboursementJpa.Montant(demande.numero().valeur(), demande.montant()),
                new DemandeRemboursementJpa.Emission(attestation.par().par().sujet(), attestation.par().le()));
    }

    /** Retour de la demande → ligne à insérer. */
    public static RetourJpa entite(Reception reception, RetourFournisseur retour) {
        return new RetourJpa(new RetourJpa.Cle(reception.locataire().valeur(), reception.id().valeur(), retour.denree().valeur()), retour.nom(),
                new RetourJpa.Rendu(retour.retour().motif().valeur(), retour.retour().quantite().valeur(), retour.prix(), retour.montant()));
    }
}
