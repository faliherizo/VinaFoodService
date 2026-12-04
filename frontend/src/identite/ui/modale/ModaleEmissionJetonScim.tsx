import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEmettreJetonScim } from "../../application/cas-utilisation/useFederation";

interface Proprietes {
  /** Un jeton est déjà actif : l'émettre de nouveau révoque l'ancien. */
  readonly estRenouvellement: boolean;
  readonly onFermer: () => void;
}

type Copie = "aucune" | "faite" | "refusee";

/** Jeton émis, sélectionné au focus et copiable ; le navigateur peut refuser le presse-papiers, d'où le repli sur la sélection. */
function JetonEmis({ jeton }: { readonly jeton: string }) {
  const { t } = useTranslation();
  const id = useId();
  const [copie, setCopie] = useState<Copie>("aucune");
  const copier = () => {
    navigator.clipboard.writeText(jeton).then(() => { setCopie("faite"); }, () => { setCopie("refusee"); });
  };
  return (
    <>
      <p>{t("federation.scim.emission.unique")}</p>
      <label htmlFor={`${id}-jeton`}>{t("federation.scim.emission.jeton")}</label>
      <input id={`${id}-jeton`} type="text" readOnly value={jeton} spellCheck={false} autoComplete="off"
        onFocus={(evenement) => { evenement.currentTarget.select(); }} />
      <button type="button" className="principal" onClick={copier}>{t("federation.scim.emission.copier")}</button>
      <p role="status">{copie === "aucune" ? null : t(`federation.scim.emission.copie.${copie}`)}</p>
    </>
  );
}

/**
 * Émission du jeton SCIM (VF-26, CA-1, CA-15) : seule son empreinte est conservée, le jeton n'est donc montré qu'ici, une fois. Le
 * renouveler révoque le précédent à l'instant, d'où l'avertissement avant la confirmation.
 */
export function ModaleEmissionJetonScim({ estRenouvellement, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const emission = useEmettreJetonScim();
  const emis = emission.data;
  return (
    <ModaleDialogue titre={t("federation.scim.emission.titre")} onFermer={onFermer}>
      {emission.isError && <AlerteErreur erreur={emission.error} />}
      {emis === undefined ? (
        <>
          <p>{t(estRenouvellement ? "federation.scim.emission.avertissementRenouvellement" : "federation.scim.emission.explication")}</p>
          <button type="button" className="principal" disabled={emission.isPending} onClick={() => { emission.mutate(); }}>
            {t("federation.scim.emission.confirmer")}
          </button>
        </>
      ) : <JetonEmis jeton={emis.jeton} />}
    </ModaleDialogue>
  );
}
