import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirHotes } from "../../application/cas-utilisation/useEchanges";
import type { HotesAutorises } from "../../domaine/modele/Echanges";
import { hotesSaisis } from "../../domaine/regle/echanges";

interface Proprietes {
  readonly hotes: HotesAutorises;
  readonly onFermer: () => void;
}

/** Liste des hôtes que les connecteurs peuvent appeler (OWASP API7), remplacée en entier sur la version lue. */
export function ModaleHotes({ hotes, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [texte, setTexte] = useState(hotes.hotes.join("\n"));
  const definir = useDefinirHotes();
  const code = definir.error instanceof ErreurApi ? definir.error.erreurDuChamp("hotes") : undefined;
  const enregistrer = () => definir.mutate({ hotes: hotesSaisis(texte), version: hotes.version }, { onSuccess: onFermer });
  return (
    <ModaleDialogue titre={t("integration.echanges.hotes.modifier")} onFermer={onFermer}>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <div className="champ">
        <label htmlFor={id}>{t("integration.echanges.hotes.champ")}</label>
        <p id={`${id}-aide`}>{t("integration.echanges.hotes.aide")}</p>
        <textarea id={id} rows={6} value={texte} aria-invalid={code !== undefined}
          aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} onChange={(evenement) => setTexte(evenement.target.value)} />
        {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
      </div>
      <div className="actions">
        <button type="button" disabled={definir.isPending} onClick={enregistrer}>{t("integration.echanges.hotes.enregistrer")}</button>
      </div>
    </ModaleDialogue>
  );
}
