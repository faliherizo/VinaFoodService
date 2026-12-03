package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Attestation;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.Effacement;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.MotifDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Demande et attestation de destruction dans la colonne {@code destruction} du registre des tenants (ADR 0017), en portée plateforme
 * (ADR 0011) : aucune autre table ne reconnaît cette portée.
 */
@Repository
public class DestructionRepositoryAdaptateur implements DestructionRepository {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;
    private final JsonMapper json;

    /** Forme stockée : la demande, puis l'attestation (nulle tant que la destruction n'est pas exécutée). */
    record Document(String demandeur, String motif, Instant demandeeLe, AttestationDocument attestation) {
    }

    /** Attestation stockée. */
    record AttestationDocument(String approbateur, Instant executeeLe, Map<String, Long> decompte, Instant sauvegardesExpirentLe,
                               String empreinte) {
    }

    public DestructionRepositoryAdaptateur(JdbcClient jdbc, PorteePlateforme portee, JsonMapper json) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DemandeDestruction> charger(LocataireId locataire) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.DESTRUCTION).param("id", locataire.valeur()).query(String.class).optional()
                .map(texte -> domaine(locataire, json.readValue(texte, Document.class)));
    }

    @Override
    @Transactional
    public void ajouter(DemandeDestruction demande) {
        enregistrer(demande);
    }

    @Override
    @Transactional
    public void attester(DemandeDestruction demande) {
        enregistrer(demande);
    }

    private void enregistrer(DemandeDestruction destruction) {
        portee.appliquer();
        DemandeDestruction.Demande demande = destruction.demande();
        Document document = new Document(demande.demandeur().sujet(), demande.motif().texte(), demande.demandeeLe(),
                destruction.attestation().map(DestructionRepositoryAdaptateur::document).orElse(null));
        jdbc.sql(LocataireSql.ENREGISTRER_DESTRUCTION).param("id", demande.locataire().valeur()).param("destruction",
                json.writeValueAsString(document)).update();
    }

    private static AttestationDocument document(Attestation attestation) {
        Effacement effacement = attestation.effacement();
        return new AttestationDocument(effacement.approbateur().sujet(), effacement.executeeLe(), effacement.decompte(),
                effacement.sauvegardesExpirentLe(), attestation.empreinte());
    }

    private static DemandeDestruction domaine(LocataireId locataire, Document document) {
        Optional<Attestation> attestation = Optional.ofNullable(document.attestation()).map(a -> new Attestation(new Effacement(
                new Acteur(a.approbateur()), a.executeeLe(), a.decompte(), a.sauvegardesExpirentLe()), a.empreinte()));
        return new DemandeDestruction(new DemandeDestruction.Demande(locataire, new Acteur(document.demandeur()),
                new MotifDestruction(document.motif()), document.demandeeLe()), attestation);
    }
}
