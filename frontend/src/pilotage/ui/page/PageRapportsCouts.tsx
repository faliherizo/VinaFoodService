import { useId } from "react";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRapportCouts, useReferencesPilotage } from "../../application/cas-utilisation/usePilotage";
import type { ParametresRapport, ReferencesPilotage } from "../../domaine/modele/Rapport";
import { aDesDonnees, parametresDemandes, parametresParDefaut, versRecherche } from "../../domaine/regle/rapports";
import { BarreExports } from "../composant/BarreExports";
import { ExplicationRapport } from "../composant/ExplicationRapport";
import { FormulaireRapport } from "../composant/FormulaireRapport";
import { GraphiqueComparaison } from "../composant/GraphiqueComparaison";
import { SectionEvolution } from "../composant/SectionEvolution";
import { TableauRapport } from "../composant/TableauRapport";
import { useFormatsRapport, type FormatsRapport } from "../composant/useFormatsRapport";

interface ProprietesResultat {
  readonly parametres: ParametresRapport;
  readonly page: number;
  readonly formats: FormatsRapport;
  readonly onPage: (page: number) => void;
}

/** Rapport produit : graphique de comparaison, tableau d'attribution, facteurs ; « Aucune donnée pour … » sans ligne. */
function ResultatRapport({ parametres, page, formats, onPage }: ProprietesResultat) {
  const { t } = formats;
  const id = useId();
  const rapport = useRapportCouts(parametres, page);
  if (rapport.isPending) return <p role="status">{t("pilotage.enPreparation")}</p>;
  if (rapport.isError) return <AlerteErreur erreur={rapport.error} />;
  const donnees = rapport.data;
  const periodeA = formats.periode(donnees.periodicite, donnees.periodeA);
  if (!aDesDonnees(donnees)) {
    const vide = donnees.periodeB === null ? t("pilotage.aucuneDonnee", { periode: periodeA })
      : t("pilotage.aucuneDonneeComparee", { a: periodeA, b: formats.periode(donnees.periodicite, donnees.periodeB) });
    return <p role="status" className="rapport-vide">{vide}</p>;
  }
  return (
    <section aria-labelledby={id} className="section-rapport">
      <h2 id={id}>{t(`pilotage.titreRapport.${donnees.rapport}`, { periode: formats.periode(donnees.periodicite,
        donnees.periodeB ?? donnees.periodeA) })}</h2>
      <GraphiqueComparaison rapport={donnees} formats={formats} />
      <TableauRapport rapport={donnees} formats={formats} />
      <Pagination page={donnees.lignes.page} totalPages={donnees.lignes.totalPages} onChanger={onPage} />
      <ExplicationRapport rapport={donnees} formats={formats} />
    </section>
  );
}

interface ProprietesContenu {
  readonly references: ReferencesPilotage;
  readonly parametres: ParametresRapport | null;
  readonly page: number;
  readonly formats: FormatsRapport;
  readonly onProduire: (parametres: ParametresRapport, page: number) => void;
}

function Contenu({ references, parametres, page, formats, onProduire }: ProprietesContenu) {
  const rapport = useRapportCouts(parametres, page);
  const valeurs = parametres ?? parametresParDefaut(new Date());
  return (
    <>
      <FormulaireRapport key={JSON.stringify(valeurs)} references={references} valeurs={valeurs} erreur={rapport.error} formats={formats}
        onProduire={(choisis) => onProduire(choisis, 1)} />
      {parametres === null ? <p>{formats.t("pilotage.invitation")}</p> : (
        <>
          <ResultatRapport parametres={parametres} page={page} formats={formats} onPage={(suivante) => onProduire(parametres, suivante)} />
          <SectionEvolution parametres={parametres} formats={formats} />
        </>
      )}
    </>
  );
}

/**
 * « Rapports de coûts » (VF-24 ; EF-13 à EF-16, maquette 21) : périodes, consolidation, comparaison entre sites et entre périodes,
 * évolution et attribution des variations ; exports CSV et PDF. Les paramètres vivent dans l'adresse.
 */
export function PageRapportsCouts() {
  const formats = useFormatsRapport();
  const { t } = formats;
  const [adresse, setAdresse] = useSearchParams();
  const references = useReferencesPilotage();
  const parametres = parametresDemandes((nom) => adresse.get(nom));
  const page = Math.max(1, Number(adresse.get("page") ?? "1") || 1);
  const produire = (choisis: ParametresRapport, numero: number) => {
    setAdresse(new URLSearchParams({ ...versRecherche(choisis), ...(numero > 1 ? { page: String(numero) } : {}) }));
  };
  return (
    <main>
      <div className="entete-rapports">
        <div>
          <h1>{t("pilotage.titre")}</h1>
          <p>{t("pilotage.explicationPage")}</p>
        </div>
        {parametres !== null && <BarreExports parametres={parametres} formats={formats} />}
      </div>
      {references.isPending && <p role="status">{t("commun.chargement")}</p>}
      {references.isError && <AlerteErreur erreur={references.error} />}
      {references.isSuccess && (
        <Contenu references={references.data} parametres={parametres} page={page} formats={formats} onProduire={produire} />
      )}
    </main>
  );
}
