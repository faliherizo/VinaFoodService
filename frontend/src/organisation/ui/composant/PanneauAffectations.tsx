import { useId, type RefObject } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAffectations } from "../../application/cas-utilisation/useAffectations";
import type { Installation } from "../../domaine/modele/Installation";
import { peutEtreTerminee, type Affectation, type Partenaire } from "../../domaine/modele/Partenaire";

interface Proprietes {
  readonly partenaire: Partenaire;
  readonly installations: readonly Installation[];
  readonly onAffecter: () => void;
  readonly onTerminer: (affectation: Affectation, site: string) => void;
  /** Titre focalisable (-1) : le focus y revient quand l'action qui l'avait ouvert disparaît (WCAG 2.4.3). */
  readonly titreRef: RefObject<HTMLHeadingElement | null>;
}

interface ProprietesLigne extends Pick<Proprietes, "onTerminer"> {
  readonly affectation: Affectation;
  readonly site: string;
}

/** Une affectation : site, début, fin exclue (ou « — »), état ; « Terminer » nomme le site et le début visés. */
function LigneAffectation({ affectation, site, onTerminer }: ProprietesLigne) {
  const { t } = useTranslation();
  return (
    <tr>
      <td>{site}</td>
      <td>{affectation.debut}</td>
      <td>{affectation.fin ?? t("organisation.partenaires.affectations.sansFin")}</td>
      <td>{t(`organisation.partenaires.affectations.etat.${affectation.etat}`)}</td>
      <td>
        {peutEtreTerminee(affectation) && (
          <button type="button" onClick={() => onTerminer(affectation, site)}>
            {t("organisation.partenaires.affectations.terminer", { site, debut: affectation.debut })}
          </button>
        )}
      </td>
    </tr>
  );
}

function TableauAffectations({ affectations, installations, onTerminer }:
  Pick<Proprietes, "installations" | "onTerminer"> & { readonly affectations: readonly Affectation[] }) {
  const { t } = useTranslation();
  const libelle = (id: string) => {
    const site = installations.find((installation) => installation.id === id);
    return site === undefined ? t("organisation.partenaires.affectations.siteInconnu") : `${site.code} — ${site.nom}`;
  };
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("organisation.partenaires.affectations.colonne.site")}</th>
          <th scope="col">{t("organisation.partenaires.affectations.colonne.debut")}</th>
          <th scope="col">{t("organisation.partenaires.affectations.colonne.fin")}</th>
          <th scope="col">{t("organisation.partenaires.affectations.colonne.etat")}</th>
          <th scope="col">{t("organisation.partenaires.affectations.colonne.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {affectations.map((affectation) => (
          <LigneAffectation key={affectation.id} affectation={affectation} site={libelle(affectation.installationId)} onTerminer={onTerminer} />
        ))}
      </tbody>
    </table>
  );
}

/** Affectations d'un prestataire aux sites qu'il dessert, les plus récentes d'abord (VF-01b, CA-5). */
export function PanneauAffectations({ partenaire, installations, onAffecter, onTerminer, titreRef }: Proprietes) {
  const { t } = useTranslation();
  const titre = useId();
  const affectations = useAffectations(partenaire.id);
  return (
    <section aria-labelledby={titre}>
      <h2 id={titre} ref={titreRef} tabIndex={-1}>{t("organisation.partenaires.affectations.titre", { nom: partenaire.nom })}</h2>
      <p>{t("organisation.partenaires.affectations.explication")}</p>
      <div className="actions">
        <button type="button" onClick={onAffecter}>{t("organisation.partenaires.affectations.affecter")}</button>
      </div>
      {affectations.isPending && <p role="status">{t("commun.chargement")}</p>}
      {affectations.isError && <AlerteErreur erreur={affectations.error} />}
      {affectations.data?.length === 0 && <p>{t("organisation.partenaires.affectations.aucune")}</p>}
      {affectations.data !== undefined && affectations.data.length > 0 && (
        <TableauAffectations affectations={affectations.data} installations={installations} onTerminer={onTerminer} />
      )}
    </section>
  );
}
