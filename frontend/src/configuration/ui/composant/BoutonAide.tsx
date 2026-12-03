import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ContenuAide } from "./ContenuAide";

/**
 * Bouton « Aide » du bandeau (MT-11, règles 1 et 2) : même place sur chaque écran (3.2.6), nom accessible qui commence par le libellé
 * visible (2.5.3) ; ouvre l'aide de l'écran courant en modale native, sans quitter l'écran.
 */
export function BoutonAide({ cle }: { readonly cle: string }) {
  const { t } = useTranslation();
  const [estOuverte, setEstOuverte] = useState(false);
  const titre = t(`aide.${cle}.titre`);
  const fermer = () => { setEstOuverte(false); };
  return (
    <>
      <button type="button" className="bouton-aide" onClick={() => { setEstOuverte(true); }}
        aria-label={t("aide.ui.nomBouton", { titre })}>{t("aide.ui.bouton")}</button>
      {estOuverte && (
        <ModaleDialogue titre={t("aide.ui.titreModale", { titre })} onFermer={fermer}>
          <ContenuAide cle={cle} />
          <p><Link to="/aide" onClick={fermer}>{t("aide.ui.toutes")}</Link></p>
        </ModaleDialogue>
      )}
    </>
  );
}
