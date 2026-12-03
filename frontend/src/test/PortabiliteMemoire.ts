import type { PortabiliteGateway } from "../portabilite/application/port/PortabiliteGateway";
import type { ExportConsigne, PageExports } from "../portabilite/domaine/modele/Export";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

/** Doublure de la portabilité : registre fixé par le test, même refus du motif que l'API, archive factice. */
export class PortabiliteMemoire implements PortabiliteGateway {
  exports: ExportConsigne[] = [];
  /** Simule un utilisateur sans la permission portabilite.exporter. */
  estRefuse = false;
  /** Simule une archive longue à préparer : l'export ne se termine pas. */
  estLong = false;

  exporter(motif: string): Promise<FichierTelecharge> {
    if (this.estLong) return new Promise(() => undefined);
    if (motif.trim().length < 5) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif", code: "portabilite.motif-invalide" }]));
    }
    this.exports.unshift({ id: `e-${String(this.exports.length + 1)}`, acteur: "moi", motif: motif.trim(), demandeeLe: "2026-11-12T15:00:00Z" });
    return Promise.resolve({ nom: "export-vinafood-20261112T150000Z.zip", contenu: new Blob(["archive"]) });
  }

  listerExports(page: number): Promise<PageExports> {
    if (this.estRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve({ elements: this.exports.slice((page - 1) * 20, page * 20), page, totalPages: Math.ceil(this.exports.length / 20),
      total: this.exports.length });
  }
}
