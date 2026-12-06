import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirCorrespondance, useObjetsInternes } from "../../application/cas-utilisation/useConnecteurFinancier";
import { TYPES_CORRESPONDANCE, type TypeCorrespondance } from "../../domaine/modele/ConnecteurFinancier";
import { Champ } from "./ModaleConnecteur";

interface ProprietesInterne {
  readonly type: TypeCorrespondance;
  readonly valeur: string;
  readonly onChanger: (interne: string) => void;
  readonly erreur: unknown;
}

/** Objet du tenant : choisi parmi les sites ou les fournisseurs ; une denrée se désigne par son identifiant (catalogue non lu ici). */
function ChampInterne({ type, valeur, onChanger, erreur }: ProprietesInterne) {
  const { t } = useTranslation();
  const objets = useObjetsInternes(type);
  if (type === "ARTICLE") {
    return (
      <Champ libelle={t("integration.financier.correspondances.denree")} champ="interne" erreur={erreur}
        aide={t("integration.financier.correspondances.aideDenree")}>
        {(id, decrit, invalide) => <input id={id} type="text" autoComplete="off" value={valeur} aria-describedby={decrit}
          aria-invalid={invalide} onChange={(evenement) => onChanger(evenement.target.value.trim())} />}
      </Champ>
    );
  }
  return (
    <Champ libelle={t(`integration.financier.correspondances.interne.${type}`)} champ="interne" erreur={erreur}>
      {(id, decrit, invalide) => (
        <select id={id} value={valeur} aria-describedby={decrit} aria-invalid={invalide} onChange={(evenement) => onChanger(evenement.target.value)}>
          <option value="">{t("integration.financier.correspondances.choisir")}</option>
          {(objets.data ?? []).map((objet) => <option key={objet.id} value={objet.id}>{`${objet.code} — ${objet.nom}`}</option>)}
        </select>
      )}
    </Champ>
  );
}

/** Associe un code du système comptable à un site, un fournisseur ou une denrée du tenant. */
export function ModaleCorrespondance({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const [type, setType] = useState<TypeCorrespondance>("CENTRE_COUTS");
  const [code, setCode] = useState("");
  const [interne, setInterne] = useState("");
  const definir = useDefinirCorrespondance();
  const changerType = (valeur: TypeCorrespondance) => { setType(valeur); setInterne(""); };
  return (
    <ModaleDialogue titre={t("integration.financier.correspondances.ajouter")} onFermer={onFermer}>
      {definir.isError && <AlerteErreur erreur={definir.error} />}
      <Champ libelle={t("integration.financier.correspondances.type")} champ="type" erreur={definir.error}>
        {(id) => (
          <select id={id} value={type} onChange={(evenement) => changerType(evenement.target.value as TypeCorrespondance)}>
            {TYPES_CORRESPONDANCE.map((valeur) => <option key={valeur} value={valeur}>{t(`integration.financier.correspondances.types.${valeur}`)}</option>)}
          </select>
        )}
      </Champ>
      <Champ libelle={t("integration.financier.correspondances.code")} champ="code" erreur={definir.error}
        aide={t("integration.financier.correspondances.aideCode")}>
        {(id, decrit, invalide) => <input id={id} type="text" autoComplete="off" value={code} aria-describedby={decrit} aria-invalid={invalide}
          onChange={(evenement) => setCode(evenement.target.value.trim())} />}
      </Champ>
      <ChampInterne type={type} valeur={interne} onChanger={setInterne} erreur={definir.error} />
      <div className="actions">
        <button type="button" disabled={definir.isPending || code === "" || interne === ""}
          onClick={() => definir.mutate({ type, code, interne }, { onSuccess: onFermer })}>
          {t("integration.financier.correspondances.enregistrer")}
        </button>
      </div>
    </ModaleDialogue>
  );
}
