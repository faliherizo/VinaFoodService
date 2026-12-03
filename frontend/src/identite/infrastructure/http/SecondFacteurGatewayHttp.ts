import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { SecondFacteurGateway } from "../../application/port/SecondFacteurGateway";
import type {
  ConfirmationEnrolement, EnrolementSecondFacteur, EtatSecondFacteur, VerificationSecondFacteur,
} from "../../domaine/modele/SecondFacteur";
import type { SessionLocaleDto } from "../dto/ConnexionLocaleDto";
import type { CodesSecoursDto, EnrolementSecondFacteurDto, EtatSecondFacteurDto } from "../dto/SecondFacteurDto";

const SECOND_FACTEUR = "/api/v1/connexion/second-facteur";

/** Second facteur (VM-06 §4) : le défi et les codes ne passent que dans le corps, jamais dans l'URL. */
export class SecondFacteurGatewayHttp implements SecondFacteurGateway {
  constructor(private readonly http: ClientHttp) {}

  async verifier(verification: VerificationSecondFacteur): Promise<string> {
    return (await this.http.envoyer<SessionLocaleDto>(SECOND_FACTEUR, verification)).jeton;
  }

  async etat(): Promise<EtatSecondFacteur> {
    const lu = await this.http.lire<EtatSecondFacteurDto>(SECOND_FACTEUR);
    return { estActif: lu.estActif, codesSecoursRestants: lu.codesSecoursRestants };
  }

  async demarrerEnrolement(motDePasse: string): Promise<EnrolementSecondFacteur> {
    const enrolement = await this.http.envoyer<EnrolementSecondFacteurDto>(`${SECOND_FACTEUR}/enrolement`, { motDePasse });
    return { cle: enrolement.cle, uri: enrolement.uri, qr: enrolement.qr };
  }

  async confirmerEnrolement(confirmation: ConfirmationEnrolement): Promise<readonly string[]> {
    return (await this.http.envoyer<CodesSecoursDto>(`${SECOND_FACTEUR}/enrolement/confirmation`,
      { code: confirmation.code, motDePasse: confirmation.motDePasse })).codesSecours;
  }
}
