package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LangueAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.CanauxCourrielAvisDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ParametresCourrielsAvisDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.CanalCourrielAvisJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresCourrielsAvisJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Canaux courriel des avis et plafond du tenant sur Spring Data JPA (VF-59, ADR 0186) : tenant appliqué (RLS) ; les canaux consentis
 * d'un passage sont verrouillés ({@code FOR UPDATE}) jusqu'à la fin de la transaction qui réserve les envois.
 */
@Repository
public class CanauxCourrielAvisAdaptateur implements CanauxCourrielAvisRepository {

    private final CanauxCourrielAvisDepot canaux;
    private final ParametresCourrielsAvisDepot parametres;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CanauxCourrielAvisAdaptateur(CanauxCourrielAvisDepot canaux, ParametresCourrielsAvisDepot parametres, EntityManager entites,
                                        PorteeLocataire portee) {
        this.canaux = canaux;
        this.parametres = parametres;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CanalCourrielAvis> charger(LocataireId locataire, String destinataire) {
        portee.appliquer(locataire);
        return canaux.findByLocataireIdAndDestinataire(locataire.valeur(), destinataire).map(CanauxCourrielAvisAdaptateur::domaine);
    }

    @Override
    @Transactional
    public List<CanalCourrielAvis> consentisPourEnvoi(LocataireId locataire, Set<String> destinataires) {
        if (destinataires.size() > DESTINATAIRES_MAX) {
            throw new IllegalArgumentException("au plus " + DESTINATAIRES_MAX + " destinataires par passage : " + destinataires.size());
        }
        if (destinataires.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return canaux.consentis(locataire.valeur(), destinataires).stream().map(CanauxCourrielAvisAdaptateur::domaine).toList();
    }

    @Override
    @Transactional
    public void enregistrer(CanalCourrielAvis canal) {
        portee.appliquer(canal.locataire());
        entites.merge(jpa(canal));
    }

    @Override
    @Transactional(readOnly = true)
    public PlafondCourrielsAvis plafond(LocataireId locataire) {
        portee.appliquer(locataire);
        return parametres.findById(locataire.valeur()).map(ligne -> new PlafondCourrielsAvis(ligne.plafondQuotidien()))
                .orElseGet(PlafondCourrielsAvis::parDefaut);
    }

    @Override
    @Transactional
    public void fixerPlafond(LocataireId locataire, PlafondCourrielsAvis plafond, Acteur auteur, Instant le) {
        portee.appliquer(locataire);
        entites.merge(new ParametresCourrielsAvisJpa(locataire.valeur(), plafond.parJour(), auteur.sujet(), le));
    }

    private static CanalCourrielAvisJpa jpa(CanalCourrielAvis canal) {
        CanalCourrielAvis.Etat etat = canal.etat();
        Optional<CanalCourrielAvis.Consentement> consentement = etat.consentement();
        CanalCourrielAvisJpa.Consentement colonnes = new CanalCourrielAvisJpa.Consentement(
                consentement.map(CanalCourrielAvis.Consentement::le).orElse(null), consentement.map(donne -> donne.langue().etiquette()).orElse(null),
                consentement.map(CanalCourrielAvis.Consentement::finalite).orElse(null));
        return new CanalCourrielAvisJpa(new CanalCourrielAvisJpa.Cle(canal.locataire().valeur(), canal.id()), canal.destinataire(),
                new CanalCourrielAvisJpa.Etat(colonnes, etat.retireLe().orElse(null),
                        new CanalCourrielAvisJpa.Envois(etat.envois().debut().orElse(null), etat.envois().nombre())));
    }

    private static CanalCourrielAvis domaine(CanalCourrielAvisJpa ligne) {
        CanalCourrielAvisJpa.Consentement consentement = ligne.consentement();
        Optional<CanalCourrielAvis.Consentement> donne = Optional.ofNullable(consentement).filter(colonnes -> colonnes.consentiLe() != null)
                .map(colonnes -> new CanalCourrielAvis.Consentement(colonnes.consentiLe(),
                        LangueAvis.parEtiquette(colonnes.langue()).orElse(LangueAvis.DEFAUT), colonnes.finalite()));
        CanalCourrielAvisJpa.Envois envois = ligne.envois();
        return new CanalCourrielAvis(ligne.id(), new LocataireId(ligne.locataireId()), ligne.destinataire(), new CanalCourrielAvis.Etat(donne,
                Optional.ofNullable(ligne.retireLe()), new CanalCourrielAvis.Envois(Optional.ofNullable(envois.periodeDebut()), envois.envois())));
    }
}
