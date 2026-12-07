import { formatarData, nomePorId } from "../consultas/formatoConsulta";

export function dataDeHoje(agora = new Date()) {
  const mes = String(agora.getMonth() + 1).padStart(2, "0");
  const dia = String(agora.getDate()).padStart(2, "0");
  return `${agora.getFullYear()}-${mes}-${dia}`;
}

export function inicioDoMes(agora = new Date()) {
  return `${dataDeHoje(agora).slice(0, 8)}01`;
}

const STATUS_EM_ABERTO = ["AGENDADA", "CONFIRMADA"];

/**
 * Listas do painel montadas com os registros já carregados da API (agenda do dia, ocupação por quarto
 * e pendências). Os totais gerenciais vêm dos endpoints /indicadores.
 */
export function montarPainel({ pacientes, profissionais, consultas, quartos, internacoes, hoje }) {
  const listaConsultas = Array.isArray(consultas) ? consultas : [];
  const listaQuartos = Array.isArray(quartos) ? quartos : [];
  const listaInternacoes = Array.isArray(internacoes) ? internacoes : [];

  const consultasDeHoje = listaConsultas
    .filter((consulta) => consulta.data === hoje && STATUS_EM_ABERTO.includes(consulta.status))
    .sort((a, b) => String(a.horario).localeCompare(String(b.horario)));

  const ocupacao = listaQuartos
    .map((quarto) => ({
      id: quarto.id,
      numero: quarto.numeroIdentificacao,
      andar: quarto.andar,
      capacidade: Number(quarto.capacidadeMaxima) || 0,
      ocupacao: Number(quarto.ocupacaoAtual) || 0,
      situacao: quarto.situacao,
    }))
    .sort((a, b) => String(a.numero).localeCompare(String(b.numero), "pt-BR", { numeric: true }));

  const alertas = [];
  listaConsultas
    .filter((consulta) => STATUS_EM_ABERTO.includes(consulta.status) && consulta.data && consulta.data <= hoje)
    .sort((a, b) => String(a.data).localeCompare(String(b.data)) || String(a.horario).localeCompare(String(b.horario)))
    .forEach((consulta) => {
      alertas.push({
        id: `consulta-${consulta.id}`,
        gravidade: consulta.data < hoje ? "atraso" : "pendente",
        titulo: consulta.data < hoje ? "Consulta em aberto com data passada" : "Consulta de hoje ainda não iniciada",
        detalhe: `${formatarData(consulta.data)} · ${consulta.horario || "—"} · ${nomePorId(pacientes, consulta.pacienteId) || "Paciente"} · ${nomePorId(profissionais, consulta.profissionalId) || "Profissional"}`,
      });
    });
  listaInternacoes
    .filter((internacao) => !internacao.dataEfetivaAlta)
    .sort((a, b) => String(a.dataPrevistaAlta).localeCompare(String(b.dataPrevistaAlta)))
    .forEach((internacao) => {
      const quarto = listaQuartos.find((item) => String(item.id) === String(internacao.quartoId));
      const atrasada = internacao.dataPrevistaAlta && internacao.dataPrevistaAlta < hoje;
      alertas.push({
        id: `internacao-${internacao.id}`,
        gravidade: atrasada ? "atraso" : "pendente",
        titulo: atrasada ? "Internação com alta prevista em atraso" : "Internação em aberto",
        detalhe: `${nomePorId(pacientes, internacao.pacienteId) || "Paciente"} · quarto ${quarto?.numeroIdentificacao || "—"} · previsão ${formatarData(internacao.dataPrevistaAlta)}`,
      });
    });

  return { consultasDeHoje, ocupacao, alertas };
}
