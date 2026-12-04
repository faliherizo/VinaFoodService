import { useTranslation } from "react-i18next";
import { codesDuGroupe } from "../../domaine/regle/erreursSaisie";

interface Proprietes {
  readonly erreur: unknown;
  /** Champ de liste (`ingredients`, `etapes`, `ustensiles`) : ses erreurs et celles de ses lignes. */
  readonly champ: string;
  readonly id: string;
}

/** Erreurs d'un groupe de champs, dites en texte dans le groupe (3.3.1) ; une erreur par motif. */
export function ListeErreursGroupe({ erreur, champ, id }: Proprietes) {
  const { t } = useTranslation();
  const codes = codesDuGroupe(erreur, champ);
  if (codes.length === 0) return null;
  return (
    <ul id={id} className="erreurs-ligne">
      {codes.map((code) => <li key={code} className="erreur-champ">{t(`commun.erreur.${code}`)}</li>)}
    </ul>
  );
}
