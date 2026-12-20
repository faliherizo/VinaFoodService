package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleAttendu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatArticle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifRetourId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteRecue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Substitution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Colonnes natives des réceptions → valeurs du domaine (les colonnes sont lues dans l'ordre de {@code ReceptionSql}). */
public final class ReceptionPersistanceMappeur {

    private ReceptionPersistanceMappeur() {
    }

    /** {@code ARTICLES} : denrée, nom, unité, facteur, commandée, prix. */
    public static ArticleAttendu article(Object[] colonnes) {
        return new ArticleAttendu(new DenreeId((UUID) colonnes[0]), (String) colonnes[1], new UniteId((UUID) colonnes[2]),
                (BigDecimal) colonnes[3], new ArticleAttendu.Commande((BigDecimal) colonnes[4], (BigDecimal) colonnes[5]));
    }

    /** {@code DERNIERS_CONSTATS} ; le numéro de lot du fournisseur (VF-55) vient en dernier. */
    public static ConstatSaisi constat(Object[] colonnes) {
        BigDecimal retournee = (BigDecimal) colonnes[2];
        Optional<Retour> retour = Optional.ofNullable((UUID) colonnes[3])
                .map(motif -> new Retour(new MotifRetourId(motif), new QuantiteRecue(retournee)));
        Optional<Substitution> substitution = Optional.ofNullable((String) colonnes[4])
                .map(description -> new Substitution(description, Optional.ofNullable((BigDecimal) colonnes[5]), (Boolean) colonnes[6]));
        ConstatArticle constat = new ConstatArticle(new QuantiteRecue((BigDecimal) colonnes[1]), retour, substitution,
                Optional.ofNullable(colonnes[7]).map(ReceptionPersistanceMappeur::jour),
                Optional.ofNullable((String) colonnes[10]).map(NumeroLotFournisseur::new));
        return new ConstatSaisi(new DenreeId((UUID) colonnes[0]), constat, new Acte(new Acteur((String) colonnes[8]),
                instant(colonnes[9])));
    }

    /** {@code RETOURS} : denrée, nom, motif, quantité, prix. */
    public static RetourFournisseur retour(Object[] colonnes) {
        return new RetourFournisseur(new DenreeId((UUID) colonnes[0]), (String) colonnes[1], new Retour(new MotifRetourId((UUID) colonnes[2]),
                new QuantiteRecue((BigDecimal) colonnes[3])), (BigDecimal) colonnes[4]);
    }

    public static LocalDate jour(Object colonne) {
        return (LocalDate) colonne;
    }

    public static Instant instant(Object colonne) {
        return (Instant) colonne;
    }
}
