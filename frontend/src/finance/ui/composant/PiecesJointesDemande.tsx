import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useJoindrePiece, usePiecesJointes, useTelechargerPiece } from "../../application/cas-utilisation/useControlePrix";
import type { EtatDemande, PieceJointe } from "../../domaine/modele/ControlePrix";
import { peutJoindre, PIECE_REQUISE, PIECE_TROP_LOURDE, PIECES_MAX, pieceTropLourde, TYPES_PIECE } from "../../domaine/regle/piecesJointes";
import { codeDuChamp, ErreurDeChamp, ErreursRestantes } from "./ErreurDeChamp";

interface Proprietes {
  readonly demandeId: string;
  readonly etat: EtatDemande;
  /** `finance.controle.saisir` hors fournisseur : joindre une pièce. */
  readonly peutSaisir: boolean;
}

/** Ajout d'une pièce : un fichier absent ou trop lourd n'est pas envoyé ; le serveur juge le format et le contenu par les octets. */
function AjoutPiece({ demandeId }: { readonly demandeId: string }) {
  const { t } = useTranslation();
  const id = useId();
  const ajout = useJoindrePiece(demandeId);
  const [refusLocal, setRefusLocal] = useState<string | undefined>(undefined);
  const code = refusLocal ?? codeDuChamp(ajout.error, "fichier") ?? codeDuChamp(ajout.error, "nom");
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const fichier = (formulaire.elements.namedItem("fichier") as HTMLInputElement).files?.item(0) ?? null;
    const refus = fichier === null ? PIECE_REQUISE : pieceTropLourde(fichier) ? PIECE_TROP_LOURDE : undefined;
    setRefusLocal(refus);
    if (fichier === null || refus !== undefined) {
      ajout.reset();
      return;
    }
    ajout.mutate(fichier, { onSuccess: () => formulaire.reset() });
  };
  return (
    <form onSubmit={soumettre} noValidate className="ajout-piece">
      <div className="champ">
        <label htmlFor={id}>{t("controlePrix.pieces.fichier")}</label>
        <p id={`${id}-aide`} className="aide">{t("controlePrix.pieces.aideFichier", { maximum: PIECES_MAX })}</p>
        <input id={id} name="fichier" type="file" accept={TYPES_PIECE} aria-invalid={code !== undefined}
          aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
        <ErreurDeChamp id={`${id}-erreur`} code={code} />
      </div>
      <ErreursRestantes erreur={ajout.error} champs={(champ) => champ === "fichier" || champ === "nom"} />
      <div className="actions">
        <button type="submit" disabled={ajout.isPending}>{t("controlePrix.pieces.joindre")}</button>
      </div>
    </form>
  );
}

/** Liste téléchargeable : un bouton par pièce, nommé d'après le fichier, et sa taille. */
function ListePieces({ demandeId, pieces }: { readonly demandeId: string; readonly pieces: readonly PieceJointe[] }) {
  const { t, i18n } = useTranslation();
  const telechargement = useTelechargerPiece(demandeId);
  const enregistrer = useEnregistrerFichier();
  const taille = new Intl.NumberFormat(i18n.language, { style: "unit", unit: "kilobyte", maximumFractionDigits: 0 });
  if (pieces.length === 0) return <p>{t("controlePrix.pieces.aucune")}</p>;
  return (
    <>
      {telechargement.isError && <AlerteErreur erreur={telechargement.error} />}
      <ul className="liste-pieces">
        {pieces.map((piece) => (
          <li key={piece.id}>
            <button type="button" disabled={telechargement.isPending}
              onClick={() => telechargement.mutate(piece.id, { onSuccess: enregistrer })}>
              {t("controlePrix.pieces.telecharger", { nom: piece.nom })}
            </button>
            <span>{taille.format(Math.max(1, Math.round(piece.taille / 1024)))}</span>
          </li>
        ))}
      </ul>
    </>
  );
}

/** Pièces jointes d'une demande (VF-41, EF-43) : liste téléchargeable et, tant que la demande est ouverte, ajout jusqu'à cinq. */
export function PiecesJointesDemande({ demandeId, etat, peutSaisir }: Proprietes) {
  const { t } = useTranslation();
  const pieces = usePiecesJointes(demandeId);
  const lues = pieces.data;
  return (
    <section aria-labelledby={`pieces-${demandeId}`} className="pieces-jointes">
      <h3 id={`pieces-${demandeId}`}>{t("controlePrix.pieces.titre")}</h3>
      {pieces.isPending && <p role="status">{t("commun.chargement")}</p>}
      {pieces.isError && <AlerteErreur erreur={pieces.error} />}
      {lues !== undefined && <ListePieces demandeId={demandeId} pieces={lues} />}
      {peutSaisir && lues !== undefined && peutJoindre(etat, lues.length) && <AjoutPiece demandeId={demandeId} />}
    </section>
  );
}
