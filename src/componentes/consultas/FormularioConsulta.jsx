import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import { ESPECIALIDADES, rotuloAtuacao, TIPOS_CONSULTA } from "../../servicos/rotulos";
import "./FormularioConsulta.css";

const FORMULARIO_VAZIO = {
  tipo: "ROTINA",
  pacienteId: "",
  profissionalId: "",
  data: "",
  horario: "",
  especialidade: "",
  motivo: "",
  observacoesMedicas: "",
};

/**
 * Agendamento de consulta (POST /consultas). Conflito de horário do profissional ou do paciente
 * e especialidade incompatível são verificados pela API e aparecem aqui como erro.
 */
export default function FormularioConsulta({ pacientes, profissionais, aoSalvar, aoCancelar }) {
  const [dados, setDados] = useState(FORMULARIO_VAZIO);
  const [erros, setErros] = useState({});
  const [enviando, setEnviando] = useState(false);
  const [erroEnvio, setErroEnvio] = useState("");

  useEffect(() => {
    function fecharComEsc(evento) {
      if (evento.key === "Escape") aoCancelar();
    }
    document.addEventListener("keydown", fecharComEsc);
    return () => document.removeEventListener("keydown", fecharComEsc);
  }, [aoCancelar]);

  function atualizar(campo, valor) {
    setDados((atual) => {
      const proximo = { ...atual, [campo]: valor };
      if (campo === "profissionalId") {
        const profissional = profissionais.find((item) => String(item.id) === valor);
        if (profissional?.tipo === "ESPECIALISTA") {
          proximo.tipo = "ESPECIALIZADA";
          proximo.especialidade = profissional.especialidade;
        }
      }
      return proximo;
    });
    setErros((atual) => ({ ...atual, [campo]: undefined }));
  }

  function validar() {
    const encontrados = {};
    if (!TIPOS_CONSULTA[dados.tipo]) encontrados.tipo = "Selecione o tipo da consulta.";
    if (!dados.pacienteId) encontrados.pacienteId = "Selecione o paciente.";
    if (!dados.profissionalId) encontrados.profissionalId = "Selecione o profissional.";
    if (!dados.data) encontrados.data = "Informe a data da consulta.";
    if (!dados.horario) encontrados.horario = "Informe o horário da consulta.";
    if (dados.tipo === "ESPECIALIZADA" && !ESPECIALIDADES[dados.especialidade]) {
      encontrados.especialidade = "Consulta especializada exige a especialidade.";
    }
    if (dados.motivo.trim().length < 3) encontrados.motivo = "Informe o motivo da consulta.";
    return encontrados;
  }

  async function enviar(evento) {
    evento.preventDefault();
    const encontrados = validar();
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    setEnviando(true);
    setErroEnvio("");
    try {
      await aoSalvar({
        tipo: dados.tipo,
        pacienteId: Number(dados.pacienteId),
        profissionalId: Number(dados.profissionalId),
        data: dados.data,
        horario: dados.horario,
        especialidade: dados.tipo === "ESPECIALIZADA" ? dados.especialidade : null,
        motivo: dados.motivo.trim(),
        observacoesMedicas: dados.observacoesMedicas.trim(),
      });
    } catch (erro) {
      setErroEnvio(mensagemDeErro(erro));
      setEnviando(false);
    }
  }

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoCancelar();
  }

  const opcoesProfissionais = profissionais.map((profissional) => ({
    id: profissional.id,
    rotulo: `${profissional.nome} · ${rotuloAtuacao(profissional)}`,
  }));

  return (
    <div
      className="formulario-consulta-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="formulario-consulta-titulo"
      onClick={fecharSeFundo}
    >
      <form className="formulario-consulta" onSubmit={enviar} noValidate aria-busy={enviando}>
        <div className="formulario-consulta__cabecalho">
          <h2 id="formulario-consulta-titulo">Agendar consulta</h2>
          <p>
            Profissional e paciente não podem ter dois atendimentos no mesmo horário. Consulta especializada
            exige um especialista da mesma especialidade.
          </p>
        </div>
        {erroEnvio ? (
          <p className="erro-api" role="alert">
            {erroEnvio}
          </p>
        ) : null}
        <div className="formulario-consulta__grade">
          <label className="formulario-consulta__campo" htmlFor="consulta-tipo">
            <span>Tipo</span>
            <select
              id="consulta-tipo"
              value={dados.tipo}
              aria-invalid={erros.tipo ? "true" : "false"}
              onChange={(evento) => atualizar("tipo", evento.target.value)}
            >
              {Object.entries(TIPOS_CONSULTA).map(([valor, texto]) => (
                <option key={valor} value={valor}>
                  {texto}
                </option>
              ))}
            </select>
            {erros.tipo ? <small className="formulario-consulta__erro">{erros.tipo}</small> : null}
          </label>
          <CampoSelecao
            id="consulta-paciente"
            rotulo="Paciente"
            valor={dados.pacienteId}
            erro={erros.pacienteId}
            aoAlterar={(valor) => atualizar("pacienteId", valor)}
            opcoes={pacientes.map((paciente) => ({ id: paciente.id, rotulo: paciente.nome }))}
            textoVazio="Selecione o paciente"
          />
          <CampoSelecao
            id="consulta-profissional"
            rotulo="Profissional"
            valor={dados.profissionalId}
            erro={erros.profissionalId}
            aoAlterar={(valor) => atualizar("profissionalId", valor)}
            opcoes={opcoesProfissionais}
            textoVazio="Selecione o profissional"
          />
          <Campo
            id="consulta-data"
            rotulo="Data"
            tipo="date"
            valor={dados.data}
            erro={erros.data}
            aoAlterar={(valor) => atualizar("data", valor)}
          />
          <Campo
            id="consulta-hora"
            rotulo="Hora"
            tipo="time"
            valor={dados.horario}
            erro={erros.horario}
            aoAlterar={(valor) => atualizar("horario", valor)}
          />
          {dados.tipo === "ESPECIALIZADA" ? (
            <CampoSelecao
              id="consulta-especialidade"
              rotulo="Especialidade"
              valor={dados.especialidade}
              erro={erros.especialidade}
              aoAlterar={(valor) => atualizar("especialidade", valor)}
              opcoes={Object.entries(ESPECIALIDADES).map(([id, rotulo]) => ({ id, rotulo }))}
              textoVazio="Selecione a especialidade"
            />
          ) : null}
          <Campo
            id="consulta-motivo"
            rotulo="Motivo"
            valor={dados.motivo}
            erro={erros.motivo}
            largo
            aoAlterar={(valor) => atualizar("motivo", valor)}
          />
          <label className="formulario-consulta__campo formulario-consulta__campo--largo" htmlFor="consulta-observacoes">
            <span>Observações</span>
            <textarea
              id="consulta-observacoes"
              value={dados.observacoesMedicas}
              rows={3}
              onChange={(evento) => atualizar("observacoesMedicas", evento.target.value)}
            />
          </label>
        </div>
        <div className="formulario-consulta__acoes">
          <button type="button" className="formulario-consulta__cancelar" onClick={aoCancelar} disabled={enviando}>
            Cancelar
          </button>
          <button type="submit" className="formulario-consulta__salvar" disabled={enviando}>
            {enviando ? "Agendando..." : "Agendar"}
          </button>
        </div>
      </form>
    </div>
  );
}

function Campo({ id, rotulo, tipo = "text", valor, erro, aoAlterar, largo = false }) {
  const idErro = `${id}-erro`;
  return (
    <label
      className={largo ? "formulario-consulta__campo formulario-consulta__campo--largo" : "formulario-consulta__campo"}
      htmlFor={id}
    >
      <span>{rotulo}</span>
      <input
        id={id}
        type={tipo}
        value={valor}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      />
      {erro ? (
        <small id={idErro} className="formulario-consulta__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}

function CampoSelecao({ id, rotulo, valor, erro, aoAlterar, opcoes, textoVazio }) {
  const idErro = `${id}-erro`;
  return (
    <label className="formulario-consulta__campo" htmlFor={id}>
      <span>{rotulo}</span>
      <select
        id={id}
        value={valor}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      >
        <option value="">{textoVazio}</option>
        {opcoes.map((opcao) => (
          <option key={opcao.id} value={opcao.id}>
            {opcao.rotulo}
          </option>
        ))}
      </select>
      {erro ? (
        <small id={idErro} className="formulario-consulta__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}
