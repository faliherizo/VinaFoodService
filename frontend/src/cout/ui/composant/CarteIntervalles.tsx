import { useId } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useBornes } from "../../application/cas-utilisation/useCouts";
import type { Reference } from "../../domaine/modele/Cout";
import { libelleReference } from "../../domaine/regle/references";
import { formaterMontant } from "../../../commun/domaine/regle/formatsLocaux";

interface Proprietes {
  readonly typesPlat: readonly Reference[];
  readonly peutEcrire: boolean;
  readonly onModifier: () => void;
}

/** Bornes du coût par portion des types de plat bornés (EF-12), dans la devise de tenue ; les bornes elles-mêmes sont neutres. */
export function CarteIntervalles({ typesPlat, peutEcrire, onModifier }: Proprietes) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const bornes = useBornes();
  return (
    <section className="indicateur" aria-labelledby={titre}>
      <h2 id={titre}>{t("cout.intervalles.titre")}</h2>
      <p>{t("cout.intervalles.explication")}</p>
      {bornes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {bornes.isError && <AlerteErreur erreur={bornes.error} />}
      {bornes.isSuccess && bornes.data.length === 0 && <p>{t("cout.intervalles.aucune")}</p>}
      {bornes.isSuccess && bornes.data.length > 0 && (
        <ul>
          {bornes.data.map((borne) => (
            <li key={borne.typePlatId}>{t("cout.intervalles.bornes", { type: libelleReference(typesPlat, borne.typePlatId, i18n.language),
              basse: formaterMontant(borne.borneBasse, borne.devise, i18n.language),
              haute: formaterMontant(borne.borneHaute, borne.devise, i18n.language) })}</li>
          ))}
        </ul>
      )}
      {peutEcrire && <button type="button" onClick={onModifier}>{t("cout.intervalles.modifier")}</button>}
    </section>
  );
}
