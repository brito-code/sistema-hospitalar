import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import { TIPOS_QUARTO } from "../../servicos/rotulos";
import { rotuloSituacao } from "./formatoQuarto";
import "./painelLeitos.css";

const FORMULARIO_VAZIO = {
  numeroIdentificacao: "",
  andar: "",
  capacidadeMaxima: "",
  tipo: "ENFERMARIA",
};

/** Cadastro/edição de quarto. A situação (DISPONIVEL/OCUPADO) é calculada pela API a partir da ocupação. */
export default function FormularioQuarto({ quarto, quartos, aoSalvar, aoCancelar }) {
  const ocupacao = quarto?.ocupacaoAtual ?? 0;
  const [dados, setDados] = useState(() =>
    quarto
      ? {
          numeroIdentificacao: quarto.numeroIdentificacao ?? "",
          andar: String(quarto.andar ?? ""),
          capacidadeMaxima: String(quarto.capacidadeMaxima ?? ""),
          tipo: quarto.tipo ?? "ENFERMARIA",
        }
      : FORMULARIO_VAZIO,
  );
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
    setDados((atual) => ({ ...atual, [campo]: valor }));
    setErros((atual) => ({ ...atual, [campo]: undefined }));
  }

  function validar() {
    const encontrados = {};
    const numero = dados.numeroIdentificacao.trim();
    const andar = Number(dados.andar);
    const capacidade = Number(dados.capacidadeMaxima);
    const outros = quartos.filter((item) => item.id !== quarto?.id);

    if (!numero) encontrados.numeroIdentificacao = "Informe o número do quarto.";
    else if (outros.some((item) => String(item.numeroIdentificacao).trim() === numero)) {
      encontrados.numeroIdentificacao = "Já existe um quarto com este número.";
    }
    if (dados.andar === "" || !Number.isInteger(andar) || andar < 0) encontrados.andar = "Informe o andar.";
    if (!Number.isInteger(capacidade) || capacidade < 1) {
      encontrados.capacidadeMaxima = "Informe a capacidade com pelo menos 1 leito.";
    } else if (capacidade < ocupacao) {
      encontrados.capacidadeMaxima = `A capacidade não pode ser menor que a ocupação atual (${ocupacao}).`;
    }
    if (!TIPOS_QUARTO[dados.tipo]) encontrados.tipo = "Selecione o tipo do quarto.";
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
        numeroIdentificacao: dados.numeroIdentificacao.trim(),
        andar: Number(dados.andar),
        capacidadeMaxima: Number(dados.capacidadeMaxima),
        tipo: dados.tipo,
      });
    } catch (erro) {
      setErroEnvio(mensagemDeErro(erro));
      setEnviando(false);
    }
  }

  const editando = Boolean(quarto);

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoCancelar();
  }

  return (
    <div
      className="formulario-quarto-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="formulario-quarto-titulo"
      onClick={fecharSeFundo}
    >
      <form className="formulario-quarto" onSubmit={enviar} noValidate aria-busy={enviando}>
        <div className="formulario-quarto__cabecalho">
          <h2 id="formulario-quarto-titulo">{editando ? "Editar quarto" : "Novo quarto"}</h2>
          <p>O status é calculado pela API: o quarto fica ocupado quando os leitos ativos atingem a capacidade.</p>
        </div>
        {erroEnvio ? (
          <p className="erro-api" role="alert">
            {erroEnvio}
          </p>
        ) : null}
        <div className="formulario-quarto__grade">
          <Campo
            id="quarto-numero"
            rotulo="Número"
            valor={dados.numeroIdentificacao}
            erro={erros.numeroIdentificacao}
            aoAlterar={(valor) => atualizar("numeroIdentificacao", valor)}
          />
          <Campo
            id="quarto-andar"
            rotulo="Andar"
            tipo="number"
            valor={dados.andar}
            erro={erros.andar}
            aoAlterar={(valor) => atualizar("andar", valor)}
          />
          <Campo
            id="quarto-capacidade"
            rotulo="Capacidade"
            tipo="number"
            valor={dados.capacidadeMaxima}
            erro={erros.capacidadeMaxima}
            aoAlterar={(valor) => atualizar("capacidadeMaxima", valor)}
          />
          <label className="formulario-quarto__campo" htmlFor="quarto-tipo">
            <span>Tipo</span>
            <select
              id="quarto-tipo"
              value={dados.tipo}
              aria-invalid={erros.tipo ? "true" : "false"}
              onChange={(evento) => atualizar("tipo", evento.target.value)}
            >
              {Object.entries(TIPOS_QUARTO).map(([valor, texto]) => (
                <option key={valor} value={valor}>
                  {texto}
                </option>
              ))}
            </select>
            {erros.tipo ? <small className="formulario-quarto__erro">{erros.tipo}</small> : null}
          </label>
          {editando ? (
            <p className="formulario-quarto__info">
              Ocupação atual: {ocupacao}/{quarto.capacidadeMaxima} · {rotuloSituacao(quarto.situacao)}
            </p>
          ) : null}
        </div>
        <div className="formulario-quarto__acoes">
          <button type="button" className="formulario-quarto__cancelar" onClick={aoCancelar} disabled={enviando}>
            Cancelar
          </button>
          <button type="submit" className="formulario-quarto__salvar" disabled={enviando}>
            {enviando ? "Salvando..." : editando ? "Salvar alterações" : "Cadastrar"}
          </button>
        </div>
      </form>
    </div>
  );
}

function Campo({ id, rotulo, tipo = "text", valor, erro, aoAlterar }) {
  const idErro = `${id}-erro`;
  return (
    <label className="formulario-quarto__campo" htmlFor={id}>
      <span>{rotulo}</span>
      <input
        id={id}
        type={tipo}
        min={tipo === "number" ? "0" : undefined}
        value={valor}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      />
      {erro ? (
        <small id={idErro} className="formulario-quarto__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}
