import { useEffect, useState } from "react";
import { mensagemDeErro, quartosApi } from "../../servicos/api";
import { rotulo, TIPOS_QUARTO } from "../../servicos/rotulos";
import "./painelLeitos.css";

function hoje() {
  const agora = new Date();
  return `${agora.getFullYear()}-${String(agora.getMonth() + 1).padStart(2, "0")}-${String(agora.getDate()).padStart(2, "0")}`;
}

const FORMULARIO_VAZIO = {
  pacienteId: "",
  profissionalId: "",
  quartoId: "",
  dataEntrada: hoje(),
  dataPrevistaAlta: "",
  observacoes: "",
};

/**
 * Registro de internação (POST /internacoes). Os quartos oferecidos vêm de GET /quartos/disponiveis.
 * Paciente já internado (InternacaoAtivaException) e quarto sem vaga (QuartoSemVagasException)
 * voltam da API como 409 e aparecem aqui.
 */
export default function FormularioInternacao({ pacientes, profissionais, aoSalvar, aoCancelar }) {
  const [dados, setDados] = useState(FORMULARIO_VAZIO);
  const [erros, setErros] = useState({});
  const [enviando, setEnviando] = useState(false);
  const [erroEnvio, setErroEnvio] = useState("");
  const [disponiveis, setDisponiveis] = useState({ carregando: true, lista: [], erro: "" });
  const [tentativa, setTentativa] = useState(0);

  useEffect(() => {
    function fecharComEsc(evento) {
      if (evento.key === "Escape") aoCancelar();
    }
    document.addEventListener("keydown", fecharComEsc);
    return () => document.removeEventListener("keydown", fecharComEsc);
  }, [aoCancelar]);

  useEffect(() => {
    let ativo = true;
    quartosApi
      .disponiveis()
      .then((lista) => ativo && setDisponiveis({ carregando: false, lista, erro: "" }))
      .catch((erro) => ativo && setDisponiveis({ carregando: false, lista: [], erro: mensagemDeErro(erro) }));
    return () => {
      ativo = false;
    };
  }, [tentativa]);

  function atualizar(campo, valor) {
    setDados((atual) => ({ ...atual, [campo]: valor }));
    setErros((atual) => ({ ...atual, [campo]: undefined }));
  }

  function validar() {
    const encontrados = {};
    if (!dados.pacienteId) encontrados.pacienteId = "Selecione o paciente.";
    if (!dados.profissionalId) encontrados.profissionalId = "Selecione o profissional.";
    if (!dados.quartoId) encontrados.quartoId = "Selecione um quarto com vaga.";
    if (!dados.dataEntrada) encontrados.dataEntrada = "Informe a data de entrada.";
    if (dados.dataPrevistaAlta && dados.dataEntrada && dados.dataPrevistaAlta < dados.dataEntrada) {
      encontrados.dataPrevistaAlta = "A previsão de alta não pode ser anterior à entrada.";
    }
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
        pacienteId: Number(dados.pacienteId),
        profissionalId: Number(dados.profissionalId),
        quartoId: Number(dados.quartoId),
        dataEntrada: dados.dataEntrada,
        dataPrevistaAlta: dados.dataPrevistaAlta || null,
        observacoes: dados.observacoes.trim(),
      });
    } catch (erro) {
      setErroEnvio(mensagemDeErro(erro));
      setEnviando(false);
      // a ocupação pode ter mudado: recarrega a lista de quartos disponíveis
      setDisponiveis((atual) => ({ ...atual, carregando: true }));
      setTentativa((atual) => atual + 1);
    }
  }

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoCancelar();
  }

  const opcoesQuarto = disponiveis.lista.map((quarto) => ({
    id: quarto.id,
    rotulo: `Quarto ${quarto.numeroIdentificacao} · ${rotulo(TIPOS_QUARTO, quarto.tipo)} · ${quarto.ocupacaoAtual}/${quarto.capacidadeMaxima} leitos`,
  }));

  return (
    <div
      className="formulario-internacao-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="formulario-internacao-titulo"
      onClick={fecharSeFundo}
    >
      <form className="formulario-internacao" onSubmit={enviar} noValidate aria-busy={enviando}>
        <div className="formulario-internacao__cabecalho">
          <h2 id="formulario-internacao-titulo">Registrar internação</h2>
          <p>Só aparecem quartos com leito livre. O paciente não pode ter outra internação em aberto.</p>
        </div>
        {erroEnvio ? (
          <p className="erro-api" role="alert">
            {erroEnvio}
          </p>
        ) : null}
        {disponiveis.erro ? (
          <div className="erro-api" role="alert">
            <p>Não foi possível buscar os quartos disponíveis: {disponiveis.erro}</p>
            <button type="button" onClick={() => setTentativa((atual) => atual + 1)}>
              Tentar novamente
            </button>
          </div>
        ) : null}
        <div className="formulario-internacao__grade">
          <CampoSelecao
            id="internacao-paciente"
            rotulo="Paciente"
            valor={dados.pacienteId}
            erro={erros.pacienteId}
            aoAlterar={(valor) => atualizar("pacienteId", valor)}
            opcoes={pacientes.map((paciente) => ({ id: paciente.id, rotulo: paciente.nome }))}
            textoVazio="Selecione o paciente"
          />
          <CampoSelecao
            id="internacao-profissional"
            rotulo="Profissional"
            valor={dados.profissionalId}
            erro={erros.profissionalId}
            aoAlterar={(valor) => atualizar("profissionalId", valor)}
            opcoes={profissionais.map((profissional) => ({ id: profissional.id, rotulo: profissional.nome }))}
            textoVazio="Selecione o profissional"
          />
          <CampoSelecao
            id="internacao-quarto"
            rotulo="Quarto"
            valor={dados.quartoId}
            erro={erros.quartoId}
            aoAlterar={(valor) => atualizar("quartoId", valor)}
            opcoes={opcoesQuarto}
            textoVazio={
              disponiveis.carregando
                ? "Carregando quartos disponíveis..."
                : opcoesQuarto.length === 0
                  ? "Nenhum quarto com vaga"
                  : "Selecione o quarto"
            }
            largo
          />
          <Campo
            id="internacao-entrada"
            rotulo="Data de entrada"
            tipo="date"
            valor={dados.dataEntrada}
            erro={erros.dataEntrada}
            aoAlterar={(valor) => atualizar("dataEntrada", valor)}
          />
          <Campo
            id="internacao-prevista"
            rotulo="Previsão de alta (opcional)"
            tipo="date"
            valor={dados.dataPrevistaAlta}
            erro={erros.dataPrevistaAlta}
            aoAlterar={(valor) => atualizar("dataPrevistaAlta", valor)}
          />
          <label className="formulario-internacao__campo formulario-internacao__campo--largo" htmlFor="internacao-observacoes">
            <span>Observações</span>
            <textarea
              id="internacao-observacoes"
              value={dados.observacoes}
              rows={3}
              onChange={(evento) => atualizar("observacoes", evento.target.value)}
            />
          </label>
        </div>
        <div className="formulario-internacao__acoes">
          <button type="button" className="formulario-internacao__cancelar" onClick={aoCancelar} disabled={enviando}>
            Cancelar
          </button>
          <button type="submit" className="formulario-internacao__salvar" disabled={enviando}>
            {enviando ? "Registrando..." : "Registrar"}
          </button>
        </div>
      </form>
    </div>
  );
}

function Campo({ id, rotulo, tipo = "text", valor, erro, aoAlterar }) {
  const idErro = `${id}-erro`;
  return (
    <label className="formulario-internacao__campo" htmlFor={id}>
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
        <small id={idErro} className="formulario-internacao__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}

function CampoSelecao({ id, rotulo, valor, erro, aoAlterar, opcoes, textoVazio, largo = false }) {
  const idErro = `${id}-erro`;
  return (
    <label className={largo ? "formulario-internacao__campo formulario-internacao__campo--largo" : "formulario-internacao__campo"} htmlFor={id}>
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
        <small id={idErro} className="formulario-internacao__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}
