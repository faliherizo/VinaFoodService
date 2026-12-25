package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.AvisLivraisonJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ConnecteurJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EnvoiBonJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.SanteConnecteurJpa;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Passage entre le domaine des échanges et ses entités JPA ; les lignes d'un avis sont rangées en JSON (lues comme des données). */
public final class EchangesPersistanceMappeur {

    private static final TypeReference<List<LigneJson>> LIGNES = new TypeReference<>() {
    };

    private EchangesPersistanceMappeur() {
    }

    /** Ligne d'avis rangée : code, quantité, code remplacé, lot et péremption annoncés ({@code null} : aucun ou avis antérieur). */
    record LigneJson(String code, BigDecimal quantite, String remplace, String lot, LocalDate peremption) {
    }

    public static ConnecteurJpa.Reglage reglage(Connecteur.Parametres parametres) {
        return new ConnecteurJpa.Reglage(parametres.protocole().code(), parametres.adresse().map(AdresseConnecteur::valeur).orElse(null),
                parametres.secret().map(ReferenceSecret::nom).orElse(null), parametres.capacites().stream().map(Capacite::name).sorted()
                .collect(Collectors.joining(",")), parametres.frequence().heures(), parametres.actif());
    }

    public static ConnecteurJpa.Revision revision(Revision revision) {
        return new ConnecteurJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le());
    }

    public static Connecteur connecteur(ConnecteurJpa jpa) {
        ConnecteurJpa.Reglage reglage = jpa.reglage();
        return new Connecteur(new LocataireId(jpa.cle().locataireId()), new FournisseurId(jpa.cle().fournisseurId()),
                new Connecteur.Parametres(new CodeProtocole(reglage.protocole()), Optional.ofNullable(reglage.adresse())
                        .map(AdresseConnecteur::new), Optional.ofNullable(reglage.secretReference()).map(ReferenceSecret::new),
                        capacites(reglage.capacites()), new FrequenceTirage(reglage.frequenceHeures()), reglage.actif()),
                revisionDomaine(jpa.revision()));
    }

    public static Revision revisionDomaine(ConnecteurJpa.Revision revision) {
        return new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le());
    }

    public static Set<Capacite> capacites(String texte) {
        return Arrays.stream(texte.split(",")).map(Capacite::valueOf).collect(Collectors.toUnmodifiableSet());
    }

    public static SanteConnecteurJpa.Etat sante(SanteConnecteur sante) {
        return new SanteConnecteurJpa.Etat(sante.dernierSucces().orElse(null), sante.dernierEchec().map(SanteConnecteur.Echec::le)
                .orElse(null), sante.dernierEchec().map(SanteConnecteur.Echec::code).orElse(null), sante.echecsConsecutifs(),
                sante.ouvertJusqua().orElse(null), sante.prochainTirage().orElse(null));
    }

    public static SanteConnecteur sante(SanteConnecteurJpa.Etat etat) {
        return new SanteConnecteur(Optional.ofNullable(etat.dernierSucces()), Optional.ofNullable(etat.dernierEchec())
                .map(le -> new SanteConnecteur.Echec(le, etat.dernierCode())), etat.echecsConsecutifs(),
                Optional.ofNullable(etat.ouvertJusqua()), Optional.ofNullable(etat.prochainTirage()));
    }

    public static EnvoiBonJpa.Suivi suivi(EnvoiBon.Suivi suivi) {
        return new EnvoiBonJpa.Suivi(suivi.etat().name(), suivi.essais(), suivi.prochainEssai().orElse(null),
                suivi.dernierCode().orElse(null), suivi.envoyeLe().orElse(null));
    }

    public static EnvoiBon envoi(EnvoiBonJpa jpa) {
        EnvoiBonJpa.Destination destination = jpa.destination();
        EnvoiBonJpa.Suivi suivi = jpa.suivi();
        return new EnvoiBon(new EnvoiBonId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()), new EnvoiBon.Destination(
                new FournisseurId(destination.fournisseurId()), destination.commandeId(), destination.numeroCommande(),
                destination.contenu(), jpa.avenant()), new EnvoiBon.Suivi(EtatEnvoi.valueOf(suivi.etat()), suivi.essais(),
                Optional.ofNullable(suivi.prochainEssai()), Optional.ofNullable(suivi.dernierCode()), destination.programmeLe(),
                Optional.ofNullable(suivi.envoyeLe())));
    }

    public static String lignes(List<LigneAvis> lignes, JsonMapper json) {
        return json.writeValueAsString(lignes.stream().map(EchangesPersistanceMappeur::rangee).toList());
    }

    private static LigneJson rangee(LigneAvis ligne) {
        LigneAvis.Tracabilite tracabilite = ligne.tracabilite();
        return new LigneJson(ligne.code().valeur(), ligne.quantite(), ligne.remplace().map(CodeProduit::valeur).orElse(null),
                tracabilite.lot().map(NumeroLotAnnonce::valeur).orElse(null), tracabilite.peremption().orElse(null));
    }

    private static LigneAvis lue(LigneJson ligne) {
        return new LigneAvis(new CodeProduit(ligne.code()), ligne.quantite(), Optional.ofNullable(ligne.remplace()).map(CodeProduit::new),
                new LigneAvis.Tracabilite(Optional.ofNullable(ligne.lot()).map(NumeroLotAnnonce::new), Optional.ofNullable(ligne.peremption())));
    }

    public static AvisLivraison avis(AvisLivraisonJpa jpa, JsonMapper json) {
        AvisLivraisonJpa.Rattachement rattachement = jpa.rattachement();
        AvisLivraisonJpa.Contenu contenu = jpa.contenu();
        List<LigneAvis> lignes = json.readValue(contenu.lignes(), LIGNES).stream().map(EchangesPersistanceMappeur::lue).toList();
        return new AvisLivraison(new AvisLivraisonId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()), new AvisLivraison.Rattachement(
                new FournisseurId(rattachement.fournisseurId()), rattachement.commandeId(), rattachement.siteId()), new ContenuAvis(
                new NumeroAvis(contenu.numero()), rattachement.numeroCommande(), Optional.ofNullable(contenu.livraisonPrevue()), lignes),
                jpa.recuLe());
    }
}
