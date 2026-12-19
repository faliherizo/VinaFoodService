package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.List;
import java.util.Optional;

/**
 * Binaires dans un seau S3 privé (exploitation) : chiffrement au repos par la clé KMS par défaut du seau, région canadienne. Le
 * retrait d'un préfixe le parcourt par lots de 1 000 clés, la limite d'une suppression groupée ; les refus rendus clé par clé font
 * échouer le retrait, pour que la destruction du tenant s'annule et se reprenne.
 */
public class StockageBinairesObjetAdaptateur implements StockageBinaires {

    private final S3Client client;
    private final String seau;

    public StockageBinairesObjetAdaptateur(S3Client client, String seau) {
        this.client = client;
        this.seau = seau;
    }

    @Override
    public void deposer(String cle, byte[] octets, String typeMedia) {
        client.putObject(depot -> depot.bucket(seau).key(cle).contentType(typeMedia), RequestBody.fromBytes(octets));
    }

    @Override
    public Optional<byte[]> lire(String cle) {
        try {
            return Optional.of(client.getObjectAsBytes(lecture -> lecture.bucket(seau).key(cle)).asByteArray());
        } catch (NoSuchKeyException absent) {
            return Optional.empty();
        }
    }

    @Override
    public void retirerPrefixe(String prefixe) {
        client.listObjectsV2Paginator(liste -> liste.bucket(seau).prefix(prefixe)).stream()
                .map(page -> page.contents().stream().map(S3Object::key).map(cle -> ObjectIdentifier.builder().key(cle).build()).toList())
                .filter(cles -> !cles.isEmpty())
                .forEach(this::retirerLot);
    }

    private void retirerLot(List<ObjectIdentifier> cles) {
        DeleteObjectsResponse reponse = client.deleteObjects(retrait -> retrait.bucket(seau)
                .delete(Delete.builder().objects(cles).quiet(true).build()));
        if (reponse.hasErrors() && !reponse.errors().isEmpty()) {
            throw S3Exception.builder().message(reponse.errors().size() + " binaires non retirés, première cause : "
                    + reponse.errors().getFirst().code()).build();
        }
    }
}
