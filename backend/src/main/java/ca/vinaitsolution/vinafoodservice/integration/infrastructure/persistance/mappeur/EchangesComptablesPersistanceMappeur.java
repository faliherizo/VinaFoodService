package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CadencesComptables;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SanteConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SuiviEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ConnecteurComptableJpa;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.EnvoiComptableJpa;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Traductions entre le domaine des échanges comptables et leurs entités JPA (VF-27). */
public final class EchangesComptablesPersistanceMappeur {

    private EchangesComptablesPersistanceMappeur() {
    }

    public static ConnecteurComptableJpa.Reglage reglage(ConnecteurComptable.Parametres parametres) {
        ConnecteurComptable.Acces acces = parametres.acces();
        return new ConnecteurComptableJpa.Reglage(parametres.protocole().code(), acces.adresse().map(AdresseConnecteur::valeur).orElse(null),
                acces.jeton().map(AdresseConnecteur::valeur).orElse(null), acces.secret().map(ReferenceSecret::nom).orElse(null),
                parametres.capacites().stream().map(CapaciteComptable::name).sorted().collect(Collectors.joining(",")),
                parametres.cadences().budgets().heures(), parametres.cadences().factures().heures(), parametres.actif());
    }

    public static ConnecteurComptableJpa.Revision revision(Revision revision) {
        return new ConnecteurComptableJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(),
                revision.le());
    }

    public static ConnecteurComptable connecteur(ConnecteurComptableJpa jpa) {
        ConnecteurComptableJpa.Reglage reglage = jpa.reglage();
        ConnecteurComptableJpa.Revision revision = jpa.revision();
        return new ConnecteurComptable(new LocataireId(jpa.locataireId()), new ConnecteurComptable.Parametres(
                new CodeProtocole(reglage.protocole()), new ConnecteurComptable.Acces(
                Optional.ofNullable(reglage.adresse()).map(AdresseConnecteur::new), Optional.ofNullable(reglage.jeton())
                .map(AdresseConnecteur::new), Optional.ofNullable(reglage.secretReference()).map(ReferenceSecret::new)),
                capacites(reglage.capacites()), new CadencesComptables(new FrequenceTirage(reglage.frequenceBudgetsHeures()),
                new FrequenceTirage(reglage.frequenceFacturesHeures())), reglage.actif()),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le()));
    }

    public static Set<CapaciteComptable> capacites(String texte) {
        return Arrays.stream(texte.split(",")).map(CapaciteComptable::valueOf).collect(Collectors.toUnmodifiableSet());
    }

    public static ConnecteurComptableJpa.Sante sante(SanteConnecteur sante) {
        return new ConnecteurComptableJpa.Sante(sante.dernierSucces().orElse(null), sante.dernierEchec().map(SanteConnecteur.Echec::le)
                .orElse(null), sante.dernierEchec().map(SanteConnecteur.Echec::code).orElse(null), sante.echecsConsecutifs(),
                sante.ouvertJusqua().orElse(null));
    }

    public static SanteConnecteur sante(ConnecteurComptableJpa.Sante sante) {
        return new SanteConnecteur(Optional.ofNullable(sante.dernierSucces()), Optional.ofNullable(sante.dernierEchec())
                .map(le -> new SanteConnecteur.Echec(le, sante.dernierCode())), sante.echecsConsecutifs(),
                Optional.ofNullable(sante.ouvertJusqua()), Optional.empty());
    }

    public static EnvoiComptableJpa.Suivi suivi(SuiviEnvoi suivi) {
        return new EnvoiComptableJpa.Suivi(suivi.etat().name(), suivi.essais(), suivi.prochainEssai().orElse(null),
                suivi.dernierCode().orElse(null), suivi.envoyeLe().orElse(null));
    }

    public static EnvoiComptable envoi(EnvoiComptableJpa jpa) {
        EnvoiComptableJpa.Objet objet = jpa.objet();
        EnvoiComptableJpa.Suivi suivi = jpa.suivi();
        return new EnvoiComptable(new EnvoiComptableId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()), new EnvoiComptable.Objet(
                TypeEnvoiComptable.valueOf(objet.type()), objet.faitId(), objet.reference(), new EnvoiComptable.Contenu(objet.siteId(),
                objet.fournisseurId(), objet.dateEffet(), objet.montant(), objet.devise())), new SuiviEnvoi(EtatEnvoi.valueOf(suivi.etat()),
                suivi.essais(), Optional.ofNullable(suivi.prochainEssai()), Optional.ofNullable(suivi.dernierCode()), objet.programmeLe(),
                Optional.ofNullable(suivi.envoyeLe())));
    }
}
