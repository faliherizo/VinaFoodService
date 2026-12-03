import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierCatalogue } from "../../application/cas-utilisation/useModifierCatalogue";
import { useRechargerCatalogue } from "../../application/cas-utilisation/useRechargerCatalogue";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { RappelVersionCourante } from "../composant/RappelVersionCourante";
import { libelleSaisi } from "../../domaine/regle/libelleSaisi";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly onFermer: () => void;
}

/**
 * Modification des libellés d'un catalogue (MT-04 bis, CA-1, CA-2) : son code ne change pas ; se ferme une fois enregistrée.
 * Édition concurrente (EF-03) : la version lue accompagne l'enregistrement ; si une autre personne a enregistré entre-temps,
 * l'alerte la nomme et propose de recharger la version courante, rappelée par {@link RappelVersionCourante} jusqu'à
 * l'enregistrement suivant ; la saisie n'est jamais effacée.
 */
export function ModaleModificationCatalogue({ catalogue, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierCatalogue(catalogue.id);
  const rechargement = useRechargerCatalogue(catalogue.id);
  const [version, setVersion] = useState(catalogue.version);
  const [rappel, setRappel] = useState<Catalogue | null>(null);
  const conflit = modification.error instanceof ErreurApi ? modification.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    setRappel(null);
    modification.mutate({ libelles: { francais: valeurDuChamp(donnees, "libelles"), anglais: valeurDuChamp(donnees, "libelleAnglais") },
      version }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relu) => { setVersion(relu.version); setRappel(relu); modification.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("referentiel.catalogues.modification.titre", { code: catalogue.code })} onFermer={onFermer}>
      <p>{t("referentiel.catalogues.modification.explication", { code: catalogue.code })}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {modification.isError && conflit === null && <AlerteErreur erreur={modification.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelVersionCourante rappel={rappel} />
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("referentiel.champ.libelleFrancais")} nom="libelles" erreur={modification.error}
          valeurInitiale={libelleSaisi(catalogue.libelles, "fr-CA")} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleAnglais")} nom="libelleAnglais" erreur={modification.error}
          valeurInitiale={libelleSaisi(catalogue.libelles, "en-CA")} />
        <button type="submit" disabled={modification.isPending}>{t("referentiel.catalogues.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
