import type { ClientHttp } from "../../application/port/ClientHttp";
import type { Session } from "../../application/port/Session";
import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";
import { ErreurApi, type ConflitVersion, type ErreurDeChamp } from "../../domaine/erreur/ErreursApi";

interface ProblemeDto {
  readonly code?: string;
  readonly erreurs?: readonly ErreurDeChamp[];
  readonly auteur?: string;
  readonly modifieLe?: string;
}

/** Un 409 d'édition concurrente nomme l'auteur et l'instant de la version courante ; tout autre problème n'a pas de conflit. */
function conflitDe(probleme: ProblemeDto): ConflitVersion | null {
  return probleme.auteur === undefined || probleme.modifieLe === undefined ? null
    : { auteur: probleme.auteur, modifieLe: probleme.modifieLe };
}

const CODE_INCONNU = "commun.erreur-interne";
const NOM_PAR_DEFAUT = "export";

/** Nom de fichier de l'en-tête `Content-Disposition` (RFC 6266) : forme encodée `filename*` d'abord, puis `filename`. */
export function nomDuFichier(disposition: string | null): string {
  const encode = /filename\*=UTF-8''([^;]+)/i.exec(disposition ?? "");
  if (encode?.[1] !== undefined) return decodeURIComponent(encode[1]);
  const simple = /filename="?([^";]+)"?/i.exec(disposition ?? "");
  return simple?.[1] ?? NOM_PAR_DEFAUT;
}

const NON_AUTHENTIFIE = 401;

/** En-tête `If-Match` de la version lue (étiquette forte, ADR 0040), s'il y en a une. */
function siCorrespond(version: number | undefined): RequestInit {
  return version === undefined ? {} : { headers: { "If-Match": `"${String(version)}"` } };
}

/**
 * `fetch` vers l'API : jeton porteur d'une session ouverte seulement (un jeton expiré n'est pas envoyé), langue négociée, problèmes
 * RFC 9457 convertis en {@link ErreurApi}. Un refus d'authentification ferme la session : la garde renvoie à la connexion (MT-02 ter).
 */
export class ClientHttpFetch implements ClientHttp {
  constructor(
    private readonly session: Session,
    private readonly langue: () => string,
    private readonly transport: typeof fetch = fetch,
  ) {}

  lire<T>(chemin: string): Promise<T> {
    return this.executer<T>(chemin, { method: "GET" });
  }

  envoyer<T>(chemin: string, corps?: unknown, version?: number): Promise<T> {
    return this.executer<T>(chemin, { method: "POST", body: JSON.stringify(corps ?? {}), ...siCorrespond(version) });
  }

  remplacer<T>(chemin: string, corps: unknown, version?: number): Promise<T> {
    return this.executer<T>(chemin, { method: "PUT", body: JSON.stringify(corps), ...siCorrespond(version) });
  }

  deposer<T>(chemin: string, contenu: Blob, typeMedia: string): Promise<T> {
    return this.executer<T>(chemin, { method: "POST", body: contenu, headers: { "Content-Type": typeMedia } });
  }

  async supprimer(chemin: string): Promise<void> {
    await this.transmettre(chemin, { method: "DELETE" });
  }

  async telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge> {
    const reponse = await this.transmettre(chemin, corps === undefined ? { method: "GET" } : { method: "POST", body: JSON.stringify(corps) });
    return { nom: nomDuFichier(reponse.headers.get("Content-Disposition")), contenu: await reponse.blob() };
  }

  private async executer<T>(chemin: string, requete: RequestInit): Promise<T> {
    const reponse = await this.transmettre(chemin, requete);
    // Un succès sans corps (204, ou 201 dont l'adresse est dans Location) ne se lit pas comme du JSON.
    const texte = await reponse.text();
    return (texte === "" ? undefined : JSON.parse(texte)) as T;
  }

  private async transmettre(chemin: string, requete: RequestInit): Promise<Response> {
    // Appel détaché : le fetch du navigateur lève « Illegal invocation » s'il est appelé avec ce client pour « this ».
    const transport = this.transport;
    const reponse = await transport(chemin, {
      ...requete,
      // Le type du corps est JSON, sauf pour un dépôt de fichier qui nomme le sien.
      headers: {
        "Content-Type": "application/json",
        ...(requete.headers as Record<string, string> | undefined),
        ...(this.session.estOuverte() ? { Authorization: `Bearer ${this.session.jeton()}` } : {}),
        "Accept-Language": this.langue(),
      },
    });
    if (reponse.status === NON_AUTHENTIFIE) this.session.fermer("expiree");
    if (!reponse.ok) throw await ClientHttpFetch.probleme(reponse);
    return reponse;
  }

  private static async probleme(reponse: Response): Promise<ErreurApi> {
    const probleme = (await reponse.json().catch(() => ({}))) as ProblemeDto;
    return new ErreurApi(reponse.status, probleme.code ?? CODE_INCONNU, probleme.erreurs ?? [], conflitDe(probleme));
  }
}
