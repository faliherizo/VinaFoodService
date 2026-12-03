import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import {
  type ActionValeur, changementPossible, etatValeur, peutEtreRetiree, type ValeurCatalogue,
} from "../../domaine/modele/Catalogue";
import { PeriodeEffet } from "./PeriodeEffet";

interface Proprietes {
  readonly valeurs: readonly ValeurCatalogue[];
  readonly onAction: (valeur: ValeurCatalogue, action: ActionValeur) => void;
}

interface ProprietesLigne {
  readonly valeur: ValeurCatalogue;
  readonly onAction: Proprietes["onAction"];
}

const ETATS = { enVigueur: "referentiel.etat.enVigueur", suspendue: "referentiel.etat.suspendue", horsVigueur: "referentiel.etat.horsVigueur" };
const CHANGEMENTS = { suspension: "referentiel.valeurs.action.suspendre", reactivation: "referentiel.valeurs.action.reactiver" };

/** Une valeur : état écrit en toutes lettres (« Suspendue »), jamais par la seule couleur ; chaque action nomme la valeur. */
function LigneValeur({ valeur, onAction }: ProprietesLigne) {
  const { t, i18n } = useTranslation();
  const changement = changementPossible(valeur);
  return (
    <tr>
      <td>{`${valeur.code} — ${libelleTraduit(valeur.libelles, i18n.language, valeur.code)}`}</td>
      <td>{valeur.ordre}</td>
      <td><PeriodeEffet effetDu={valeur.effetDu} effetAu={valeur.effetAu} /></td>
      <td>{t(ETATS[etatValeur(valeur)])}</td>
      <td>
        <div className="actions">
          <button type="button" onClick={() => onAction(valeur, "modification")}>
            {t("referentiel.valeurs.action.modifier", { code: valeur.code })}
          </button>
          {changement !== null && (
            <button type="button" onClick={() => onAction(valeur, changement)}>{t(CHANGEMENTS[changement], { code: valeur.code })}</button>
          )}
          {peutEtreRetiree(valeur) && (
            <button type="button" onClick={() => onAction(valeur, "retrait")}>
              {t("referentiel.valeurs.action.retirer", { code: valeur.code })}
            </button>
          )}
        </div>
      </td>
    </tr>
  );
}

/** Valeurs d'un catalogue, retirées comprises (historique) ; suspendre et réactiver sont réservés aux valeurs non retirées. */
export function TableauValeurs({ valeurs, onAction }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("referentiel.valeurs.colonne.valeur")}</th>
          <th scope="col">{t("referentiel.valeurs.colonne.ordre")}</th>
          <th scope="col">{t("referentiel.valeurs.colonne.periode")}</th>
          <th scope="col">{t("referentiel.valeurs.colonne.etat")}</th>
          <th scope="col">{t("referentiel.valeurs.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {valeurs.map((valeur) => <LigneValeur key={valeur.id} valeur={valeur} onAction={onAction} />)}
      </tbody>
    </table>
  );
}
