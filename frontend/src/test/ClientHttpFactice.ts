import type { ClientHttp, EvenementFlux } from "../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";

/**
 * Client HTTP factice : répond selon le chemin, mémorise les appels (chemin, corps, version) ; un remplacement (PUT) est préfixé
 * « PUT » et mémorise la version envoyée en `If-Match` ; une suppression est préfixée « DELETE ».
 */
export class ClientHttpFactice implements ClientHttp {
  readonly appels: { chemin: string; corps?: unknown; version?: number }[] = [];

  constructor(
    private readonly reponses: Readonly<Record<string, (corps?: unknown) => unknown>>,
    private readonly flux: Readonly<Record<string, readonly EvenementFlux[]>> = {},
  ) {}

  /** Flux d'événements, préfixé « FLUX » : rend les événements prévus pour le chemin, puis se termine comme si le serveur fermait. */
  ecouter(chemin: string, surEvenement: (evenement: EvenementFlux) => void, signal: AbortSignal): Promise<void> {
    this.appels.push({ chemin: `FLUX ${chemin}` });
    const evenements = this.flux[chemin];
    if (evenements === undefined) return Promise.reject(new Error(`Flux inattendu : ${chemin}`));
    if (signal.aborted) return Promise.reject(new DOMException("interrompu", "AbortError"));
    evenements.forEach(surEvenement);
    return Promise.resolve();
  }

  lire<T>(chemin: string): Promise<T> {
    return this.repondre<T>(chemin);
  }

  envoyer<T>(chemin: string, corps?: unknown, version?: number): Promise<T> {
    return this.repondre<T>(chemin, corps, version);
  }

  remplacer<T>(chemin: string, corps: unknown, version?: number): Promise<T> {
    return this.repondre<T>(`PUT ${chemin}`, corps, version);
  }

  /** Dépôt d'un fichier, préfixé « DEPOT » ; le corps mémorisé est le type du contenu et son texte. */
  async deposer<T>(chemin: string, contenu: Blob, typeMedia: string): Promise<T> {
    return this.repondre<T>(`DEPOT ${chemin}`, { typeMedia, texte: await contenu.text() });
  }

  /** Suppression (DELETE), préfixée « DELETE ». */
  async supprimer(chemin: string): Promise<void> {
    await this.repondre<unknown>(`DELETE ${chemin}`);
  }

  /** La réponse du chemin est le texte du fichier, nommé d'après le dernier segment du chemin. */
  async telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge> {
    const texte = await this.repondre<string>(chemin, corps);
    return { nom: chemin.split("/").at(-1) ?? chemin, contenu: new Blob([texte]) };
  }

  private repondre<T>(chemin: string, corps?: unknown, version?: number): Promise<T> {
    this.appels.push({ chemin, corps, ...(version === undefined ? {} : { version }) });
    const reponse = this.reponses[chemin];
    if (reponse === undefined) return Promise.reject(new Error(`Chemin inattendu : ${chemin}`));
    try {
      return Promise.resolve(reponse(corps) as T);
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
