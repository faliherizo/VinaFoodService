import { Fragment, type ReactNode } from "react";
import { useSessionUtilisateur } from "../../application/cas-utilisation/useConfiguration";

interface Proprietes {
  /** Composant de chaque indicateur du code, par nom (CAS_SUIVIS, SIGNAUX…), fourni par la composition de l'application. */
  readonly catalogue: Readonly<Record<string, ReactNode>>;
}

/** Indicateurs du tableau de bord retenus par le tenant et permis à l'utilisateur, dans l'ordre choisi (MT-06 a, CA-1, CA-2). */
export function IndicateursConfigures({ catalogue }: Proprietes) {
  const session = useSessionUtilisateur();
  return <>{(session.data?.indicateurs ?? []).map((nom) => <Fragment key={nom}>{catalogue[nom]}</Fragment>)}</>;
}
