/**
 * Camada de acesso à API REST (Spring Boot).
 *
 * Substitui o antigo armazenamento em localStorage: toda leitura e gravação passa
 * pelos endpoints da API, que persiste no banco H2. Os adaptadores deste arquivo
 * convertem os DTOs da API para o formato usado pelas telas e vice-versa.
 *
 * A URL base pode ser trocada com a variável VITE_API_URL (arquivo .env na raiz do front).
 */

export const URL_API = String(import.meta.env?.VITE_API_URL ?? "http://localhost:8080").replace(/\/+$/, "");

/** Erro devolvido pela API (corpo ErroResposta do GlobalExceptionHandler) ou falha de conexão. */
export class ErroApi extends Error {
  constructor(mensagem, status = 0, detalhes = []) {
    super(mensagem);
    this.name = "ErroApi";
    this.status = status;
    this.detalhes = Array.isArray(detalhes) ? detalhes : [];
  }
}

/** Texto pronto para exibir na tela: mensagem da API mais os detalhes de validação, se houver. */
export function mensagemDeErro(erro) {
  if (!erro) return "";
  const detalhes = Array.isArray(erro.detalhes) && erro.detalhes.length > 0 ? ` (${erro.detalhes.join("; ")})` : "";
  return `${erro.message || "Erro inesperado"}${detalhes}`;
}

function montarUrl(caminho, parametros) {
  const busca = new URLSearchParams();
  Object.entries(parametros ?? {}).forEach(([chave, valor]) => {
    if (valor !== undefined && valor !== null && valor !== "") busca.set(chave, String(valor));
  });
  const consulta = busca.toString();
  return `${URL_API}${caminho}${consulta ? `?${consulta}` : ""}`;
}

async function requisitar(caminho, { metodo = "GET", corpo, parametros } = {}) {
  const opcoes = { method: metodo, headers: { Accept: "application/json" } };
  if (corpo !== undefined) {
    opcoes.headers["Content-Type"] = "application/json";
    opcoes.body = JSON.stringify(corpo);
  }

  let resposta;
  try {
    resposta = await fetch(montarUrl(caminho, parametros), opcoes);
  } catch {
    throw new ErroApi(
      `Não foi possível conectar à API em ${URL_API}. Verifique se o back-end está rodando.`,
      0,
    );
  }

  if (resposta.status === 204) return null;
  const texto = await resposta.text();
  let dados = null;
  if (texto) {
    try {
      dados = JSON.parse(texto);
    } catch {
      dados = null;
    }
  }

  if (!resposta.ok) {
    throw new ErroApi(dados?.mensagem || `A API respondeu com erro ${resposta.status}.`, resposta.status, dados?.detalhes);
  }
  return dados;
}

/* ------------------------------------------------------------------ */
/* Adaptadores                                                         */
/* ------------------------------------------------------------------ */

function horaCurta(valor) {
  return typeof valor === "string" ? valor.slice(0, 5) : "";
}

export function pacienteDaApi(dto) {
  return {
    id: dto.id,
    nome: dto.nome ?? "",
    cpf: dto.cpf ?? "",
    dataNascimento: dto.dataNascimento ?? "",
    idade: dto.idade ?? null,
    telefone: dto.telefone ?? "",
    email: dto.email ?? "",
    endereco: {
      logradouro: dto.endereco?.logradouro ?? "",
      numero: dto.endereco?.numero ?? "",
      complemento: dto.endereco?.complemento ?? "",
      bairro: dto.endereco?.bairro ?? "",
      cidade: dto.endereco?.cidade ?? "",
      uf: dto.endereco?.uf ?? "",
      cep: dto.endereco?.cep ?? "",
    },
  };
}

export function pacienteParaApi(paciente) {
  const endereco = paciente.endereco ?? {};
  return {
    nome: paciente.nome,
    cpf: paciente.cpf,
    dataNascimento: paciente.dataNascimento,
    telefone: paciente.telefone,
    email: paciente.email,
    endereco: {
      logradouro: endereco.logradouro,
      numero: endereco.numero,
      complemento: endereco.complemento || null,
      bairro: endereco.bairro,
      cidade: endereco.cidade,
      uf: String(endereco.uf ?? "").toUpperCase(),
      cep: endereco.cep,
    },
  };
}

export function profissionalDaApi(dto) {
  return {
    id: dto.id,
    tipo: dto.tipo,
    nome: dto.nome ?? "",
    registroProfissional: dto.registroProfissional ?? "",
    telefone: dto.telefone ?? "",
    email: dto.email ?? "",
    especialidade: dto.especialidade ?? null,
    areaCirurgica: dto.areaCirurgica ?? null,
  };
}

export function profissionalParaApi(profissional) {
  const corpo = {
    tipo: profissional.tipo,
    nome: profissional.nome,
    registroProfissional: profissional.registroProfissional,
    telefone: profissional.telefone || null,
    email: profissional.email || null,
  };
  if (profissional.tipo === "ESPECIALISTA") corpo.especialidade = profissional.especialidade;
  if (profissional.tipo === "CIRURGIAO") corpo.areaCirurgica = profissional.areaCirurgica;
  return corpo;
}

export function consultaDaApi(dto) {
  return {
    id: dto.id,
    tipo: dto.tipo,
    pacienteId: dto.pacienteId,
    profissionalId: dto.profissionalId,
    data: dto.data ?? "",
    horario: horaCurta(dto.horario),
    status: dto.status,
    motivo: dto.motivo ?? "",
    observacoesMedicas: dto.observacoesMedicas ?? "",
    especialidade: dto.especialidade ?? null,
  };
}

export function consultaParaApi(consulta) {
  return {
    tipo: consulta.tipo,
    pacienteId: Number(consulta.pacienteId),
    profissionalId: Number(consulta.profissionalId),
    data: consulta.data,
    horario: consulta.horario,
    motivo: consulta.motivo,
    observacoesMedicas: consulta.observacoesMedicas || null,
    especialidade: consulta.tipo === "ESPECIALIZADA" ? consulta.especialidade : null,
  };
}

export function quartoDaApi(dto) {
  return {
    id: dto.id,
    numeroIdentificacao: dto.numero ?? "",
    andar: dto.andar,
    capacidadeMaxima: dto.capacidadeMaxima,
    tipo: dto.tipo,
    ocupacaoAtual: dto.ocupacaoAtual ?? 0,
    situacao: dto.situacao,
  };
}

export function quartoParaApi(quarto) {
  return {
    numero: quarto.numeroIdentificacao,
    andar: Number(quarto.andar),
    capacidadeMaxima: Number(quarto.capacidadeMaxima),
    tipo: quarto.tipo,
  };
}

export function internacaoDaApi(dto) {
  return {
    id: dto.id,
    pacienteId: dto.pacienteId,
    profissionalId: dto.profissionalId,
    quartoId: dto.quartoId,
    dataEntrada: dto.dataEntrada ?? "",
    dataPrevistaAlta: dto.dataPrevistaAlta ?? "",
    dataEfetivaAlta: dto.dataEfetivaAlta ?? null,
    observacoes: dto.observacoes ?? "",
    ativa: Boolean(dto.ativa),
    diasInternado: dto.diasInternado ?? 0,
  };
}

export function internacaoParaApi(internacao) {
  return {
    pacienteId: Number(internacao.pacienteId),
    profissionalId: Number(internacao.profissionalId),
    quartoId: Number(internacao.quartoId),
    dataEntrada: internacao.dataEntrada,
    dataPrevistaAlta: internacao.dataPrevistaAlta || null,
    observacoes: internacao.observacoes || null,
  };
}

export function atendimentoDaApi(dto) {
  const [data = "", hora = ""] = String(dto.dataReferencia ?? "").split("T");
  return {
    id: dto.id,
    modalidade: dto.modalidade,
    pacienteId: dto.pacienteId,
    profissionalId: dto.profissionalId,
    data,
    horario: horaCurta(hora),
    situacao: dto.situacao ?? "",
    observacoes: dto.observacoes ?? "",
  };
}

const lista = (adaptador) => (dados) => (Array.isArray(dados) ? dados.map(adaptador) : []);

/* ------------------------------------------------------------------ */
/* Endpoints                                                           */
/* ------------------------------------------------------------------ */

export const pacientesApi = {
  listar: (nome) => requisitar("/pacientes", { parametros: { nome } }).then(lista(pacienteDaApi)),
  cadastrar: (paciente) =>
    requisitar("/pacientes", { metodo: "POST", corpo: pacienteParaApi(paciente) }).then(pacienteDaApi),
  atualizar: (id, paciente) =>
    requisitar(`/pacientes/${id}`, { metodo: "PUT", corpo: pacienteParaApi(paciente) }).then(pacienteDaApi),
  remover: (id) => requisitar(`/pacientes/${id}`, { metodo: "DELETE" }),
  atendimentos: (id) => requisitar(`/pacientes/${id}/atendimentos`).then(lista(atendimentoDaApi)),
};

export const profissionaisApi = {
  /** disponivelEm (yyyy-MM-ddTHH:mm) mantém só quem está livre numa consulta que comece nesse instante. */
  listar: (especialidade, disponivelEm) =>
    requisitar("/profissionais", { parametros: { especialidade, disponivelEm } }).then(lista(profissionalDaApi)),
  cadastrar: (profissional) =>
    requisitar("/profissionais", { metodo: "POST", corpo: profissionalParaApi(profissional) }).then(profissionalDaApi),
  atualizar: (id, profissional) =>
    requisitar(`/profissionais/${id}`, { metodo: "PUT", corpo: profissionalParaApi(profissional) }).then(
      profissionalDaApi,
    ),
  remover: (id) => requisitar(`/profissionais/${id}`, { metodo: "DELETE" }),
};

export const consultasApi = {
  /** Filtros opcionais da consulta genérica: { profissionalId, pacienteId, status, data, ordem }. */
  listar: (filtros = {}) => requisitar("/consultas", { parametros: filtros }).then(lista(consultaDaApi)),
  agendar: (consulta) =>
    requisitar("/consultas", { metodo: "POST", corpo: consultaParaApi(consulta) }).then(consultaDaApi),
  confirmar: (id) => requisitar(`/consultas/${id}/confirmar`, { metodo: "PATCH" }).then(consultaDaApi),
  iniciar: (id) => requisitar(`/consultas/${id}/iniciar`, { metodo: "PATCH" }).then(consultaDaApi),
  concluir: (id, observacoes) =>
    requisitar(`/consultas/${id}/concluir`, { metodo: "PATCH", corpo: { observacoes: observacoes || null } }).then(
      consultaDaApi,
    ),
  naoCompareceu: (id) => requisitar(`/consultas/${id}/nao-compareceu`, { metodo: "PATCH" }).then(consultaDaApi),
  cancelar: (id) => requisitar(`/consultas/${id}/cancelar`, { metodo: "PATCH" }).then(consultaDaApi),
  reagendar: (id, { data, horario }) =>
    requisitar(`/consultas/${id}/reagendar`, {
      metodo: "POST",
      corpo: { novaData: data, novoHorario: horario },
    }).then(consultaDaApi),
};

export const quartosApi = {
  listar: (situacao) => requisitar("/quartos", { parametros: { situacao } }).then(lista(quartoDaApi)),
  disponiveis: () => requisitar("/quartos/disponiveis").then(lista(quartoDaApi)),
  criar: (quarto) => requisitar("/quartos", { metodo: "POST", corpo: quartoParaApi(quarto) }).then(quartoDaApi),
  atualizar: (id, quarto) =>
    requisitar(`/quartos/${id}`, { metodo: "PUT", corpo: quartoParaApi(quarto) }).then(quartoDaApi),
};

export const internacoesApi = {
  listar: (pacienteId) => requisitar("/internacoes", { parametros: { pacienteId } }).then(lista(internacaoDaApi)),
  internar: (internacao) =>
    requisitar("/internacoes", { metodo: "POST", corpo: internacaoParaApi(internacao) }).then(internacaoDaApi),
  darAlta: (id, dataEfetivaAlta) =>
    requisitar(`/internacoes/${id}/alta`, {
      metodo: "PATCH",
      corpo: { dataEfetivaAlta: dataEfetivaAlta || null },
    }).then(internacaoDaApi),
};

export const emergenciasApi = {
  listar: (filtros = {}) => requisitar("/emergencias", { parametros: filtros }),
  /** Fila de espera; ordem = PRIORIDADE (mais grave primeiro) ou CHEGADA. */
  fila: (ordem = "PRIORIDADE") => requisitar("/emergencias/aguardando", { parametros: { ordem } }),
  registrar: (corpo) => requisitar("/emergencias", { metodo: "POST", corpo }),
  classificar: (id, prioridade) =>
    requisitar(`/emergencias/${id}/classificar`, { metodo: "PATCH", corpo: { prioridade } }),
  iniciar: (id) => requisitar(`/emergencias/${id}/iniciar`, { metodo: "PATCH" }),
  concluir: (id, observacoes) =>
    requisitar(`/emergencias/${id}/concluir`, { metodo: "PATCH", corpo: { observacoes: observacoes || null } }),
};

export const salasApi = {
  listar: () => requisitar("/salas-cirurgicas"),
  criar: (nome) => requisitar("/salas-cirurgicas", { metodo: "POST", corpo: { nome } }),
  renomear: (id, nome) => requisitar(`/salas-cirurgicas/${id}`, { metodo: "PUT", corpo: { nome } }),
  remover: (id) => requisitar(`/salas-cirurgicas/${id}`, { metodo: "DELETE" }),
};

export const procedimentosApi = {
  listar: (filtros = {}) => requisitar("/procedimentos", { parametros: filtros }),
  agendar: (corpo) => requisitar("/procedimentos", { metodo: "POST", corpo }),
  iniciar: (id) => requisitar(`/procedimentos/${id}/iniciar`, { metodo: "PATCH" }),
  concluir: (id, observacoes) =>
    requisitar(`/procedimentos/${id}/concluir`, { metodo: "PATCH", corpo: { observacoes: observacoes || null } }),
  cancelar: (id) => requisitar(`/procedimentos/${id}/cancelar`, { metodo: "PATCH" }),
};

export const indicadoresApi = {
  consultasRealizadas: (inicio, fim) =>
    requisitar("/indicadores/consultas-realizadas", { parametros: { inicio, fim } }),
  atendimentosPorModalidade: (inicio, fim) =>
    requisitar("/indicadores/atendimentos-por-modalidade", { parametros: { inicio, fim } }),
  ocupacaoQuartos: () => requisitar("/indicadores/quartos"),
  atendimentosPorProfissional: (inicio, fim) =>
    requisitar("/indicadores/atendimentos-por-profissional", { parametros: { inicio, fim } }),
};

/** Carregadores de cada coleção que o App mantém em memória. */
export const CARREGADORES = {
  pacientes: () => pacientesApi.listar(),
  profissionais: () => profissionaisApi.listar(),
  consultas: () => consultasApi.listar(),
  quartos: () => quartosApi.listar(),
  internacoes: () => internacoesApi.listar(),
};

/** Busca as coleções pedidas na API, em paralelo. Retorna { nome: lista }. */
export async function carregarRegistros(nomes = Object.keys(CARREGADORES)) {
  const listas = await Promise.all(nomes.map((nome) => CARREGADORES[nome]()));
  return Object.fromEntries(nomes.map((nome, indice) => [nome, listas[indice]]));
}
