export function formatarData(iso) {
  if (typeof iso !== "string" || !iso) return "—";
  const [ano, mes, dia] = iso.split("-");
  if (!ano || !mes || !dia) return iso;
  return `${dia}/${mes}/${ano}`;
}

export function nomePorId(lista, id) {
  if (!Array.isArray(lista)) return "";
  return lista.find((item) => String(item.id) === String(id))?.nome ?? "";
}

/** Classe visual do selo de status (reaproveita as cores já existentes em ListaConsultas.css). */
export function classeStatus(status) {
  if (status === "CONCLUIDA") return "realizada";
  if (status === "CANCELADA" || status === "NAO_COMPARECEU") return "cancelada";
  return "agendada";
}
