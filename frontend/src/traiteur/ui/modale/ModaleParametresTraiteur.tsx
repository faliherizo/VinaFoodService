import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import {
  useParametresTraiteur, useRechargerParametresTraiteur, useRemplacerParametresTraiteur,
} from "../../application/cas-utilisation/useTraiteur";
import type { ParametresTraiteur, Reference } from "../../domaine/modele/Traiteur";
import { ChampTraiteur } from "../composant/ChampTraiteur";
import { FormulaireImputation } from "../composant/FormulaireImputation";
import { OngletsTraiteur } from "../composant/OngletsTraiteur";

interface ProprietesFormulaire {
  readonly parametres: ParametresTraiteur;
  readonly onFermer: () => void;
}

/** Remplacement sur la version lue (ADR 0040) : un conflit nomme l'auteur et propose de recharger, sans effacer la saisie. */
function FormulaireParametres({ parametres, onFermer }: ProprietesFormulaire) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametresTraiteur();
  const rechargement = useRechargerParametresTraiteur();
  const [version, setVersion] = useState(parametres.version);
  const idAideAvis = useId();
  const conflit = remplacement.error instanceof ErreurApi ? remplacement.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version, saisie: { delaiMinimalHeures: valeurDuChamp(donnees, "delaiMinimalHeures"),
      avisCourrielResident: donnees.get("avisCourrielResident") === "on" } }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); remplacement.reset(); } });
  };
  return (
    <>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {remplacement.isError && conflit === null && <AlerteErreur erreur={remplacement.error} />}
      {rechargement.isSuccess && (
        <p role="status">{t("traiteur.parametres.rappel", { heures: rechargement.data.delaiMinimalHeures })}</p>
      )}
      <form onSubmit={soumettre} noValidate aria-label={t("traiteur.parametres.titre")}>
        <ChampTraiteur libelle={t("traiteur.parametres.delai")} aide={t("traiteur.parametres.aideDelai")} nom="delaiMinimalHeures"
          type="number" valeurInitiale={String(parametres.delaiMinimalHeures)} erreur={remplacement.error} />
        <div className="champ">
          <label className="case">
            <input type="checkbox" name="avisCourrielResident" defaultChecked={parametres.avisCourrielResident}
              aria-describedby={idAideAvis} />
            {t("traiteur.parametres.avisCourriel")}
          </label>
          <p id={idAideAvis}>{t("traiteur.parametres.aideAvisCourriel")}</p>
        </div>
        <button type="submit" disabled={remplacement.isPending}>{t("traiteur.parametres.enregistrer")}</button>
      </form>
    </>
  );
}

function DelaiEtAvis({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresTraiteur();
  return (
    <>
      <p>{t("traiteur.parametres.explication")}</p>
      {parametres.isSuccess && <FormulaireParametres parametres={parametres.data} onFermer={onFermer} />}
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {parametres.isPending && <p role="status">{t("commun.chargement")}</p>}
    </>
  );
}

interface Proprietes {
  /** Types de service du tenant : seuls ceux en vigueur reçoivent un forfait. */
  readonly typesTraiteur: readonly Reference[];
  readonly onFermer: () => void;
}

/**
 * Paramètres du service de traiteur du tenant, en deux onglets : délai minimal et avis au résident par courriel ; imputation au
 * budget des services servis (catégorie, forfait par personne de chaque type, ADR 0176).
 */
export function ModaleParametresTraiteur({ typesTraiteur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [onglet, setOnglet] = useState("delai");
  const onglets = [{ cle: "delai", libelle: t("traiteur.parametres.ongletDelai") },
    { cle: "imputation", libelle: t("traiteur.parametres.ongletImputation") }];
  return (
    <ModaleDialogue titre={t("traiteur.parametres.titre")} onFermer={onFermer}>
      <OngletsTraiteur libelle={t("traiteur.parametres.onglets")} onglets={onglets} actif={onglet} onChoisir={setOnglet}>
        {onglet === "delai" ? <DelaiEtAvis onFermer={onFermer} />
          : <FormulaireImputation types={typesTraiteur.filter((type) => type.estEnVigueur)} onFermer={onFermer} />}
      </OngletsTraiteur>
    </ModaleDialogue>
  );
}
