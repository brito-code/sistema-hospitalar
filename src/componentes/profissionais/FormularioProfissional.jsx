import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import { ESPECIALIDADES, TIPOS_PROFISSIONAL } from "../../servicos/rotulos";
import {
  digitos,
  emailValido,
  formatarRegistro,
  formatarTelefone,
  registroValido,
} from "./formatoProfissional";
import "./FormularioProfissional.css";

const FORMULARIO_VAZIO = {
  tipo: "CLINICO_GERAL",
  nome: "",
  registroProfissional: "",
  especialidade: "",
  areaCirurgica: "",
  telefone: "",
  email: "",
};

export default function FormularioProfissional({ profissional, profissionais, aoSalvar, aoCancelar }) {
  const [dados, setDados] = useState(() =>
    profissional
      ? {
          tipo: profissional.tipo ?? "CLINICO_GERAL",
          nome: profissional.nome ?? "",
          registroProfissional: profissional.registroProfissional ?? "",
          especialidade: profissional.especialidade ?? "",
          areaCirurgica: profissional.areaCirurgica ?? "",
          telefone: profissional.telefone ?? "",
          email: profissional.email ?? "",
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
    const nome = dados.nome.trim();
    const email = dados.email.trim().toLowerCase();
    const registro = formatarRegistro(dados.registroProfissional);
    const telefone = digitos(dados.telefone);
    const outros = profissionais.filter((item) => item.id !== profissional?.id);

    if (!TIPOS_PROFISSIONAL[dados.tipo]) encontrados.tipo = "Selecione o tipo do profissional.";
    if (nome.length < 3) encontrados.nome = "Informe o nome completo do profissional.";
    if (!registroValido(dados.registroProfissional)) {
      encontrados.registroProfissional = "Informe o registro no formato CRM-UF 00000.";
    } else if (
      outros.some((item) => formatarRegistro(item.registroProfissional).toUpperCase() === registro.toUpperCase())
    ) {
      encontrados.registroProfissional = "Já existe um profissional com este registro.";
    }
    if (dados.tipo === "ESPECIALISTA" && !ESPECIALIDADES[dados.especialidade]) {
      encontrados.especialidade = "Selecione a especialidade.";
    }
    if (dados.tipo === "CIRURGIAO" && dados.areaCirurgica.trim().length < 3) {
      encontrados.areaCirurgica = "Informe a área cirúrgica.";
    }
    if (telefone.length > 0 && telefone.length < 10) encontrados.telefone = "Informe um telefone com DDD.";
    if (email && !emailValido(email)) encontrados.email = "Informe um e-mail válido.";
    else if (email && outros.some((item) => String(item.email).trim().toLowerCase() === email)) {
      encontrados.email = "Já existe um profissional com este e-mail.";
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
        tipo: dados.tipo,
        nome: dados.nome.trim(),
        registroProfissional: formatarRegistro(dados.registroProfissional),
        especialidade: dados.tipo === "ESPECIALISTA" ? dados.especialidade : null,
        areaCirurgica: dados.tipo === "CIRURGIAO" ? dados.areaCirurgica.trim() : null,
        telefone: formatarTelefone(dados.telefone),
        email: dados.email.trim().toLowerCase(),
      });
    } catch (erro) {
      setErroEnvio(mensagemDeErro(erro));
      setEnviando(false);
    }
  }

  const editando = Boolean(profissional);

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoCancelar();
  }

  return (
    <div
      className="formulario-profissional-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="formulario-profissional-titulo"
      onClick={fecharSeFundo}
    >
      <form className="formulario-profissional" onSubmit={enviar} noValidate aria-busy={enviando}>
        <div className="formulario-profissional__cabecalho">
          <h2 id="formulario-profissional-titulo">
            {editando ? "Editar profissional" : "Cadastrar profissional"}
          </h2>
          <p>
            {editando
              ? "O tipo do profissional não pode ser alterado depois do cadastro."
              : "Escolha o tipo: o especialista atende consultas especializadas e o cirurgião, procedimentos."}
          </p>
        </div>
        {erroEnvio ? (
          <p className="erro-api" role="alert">
            {erroEnvio}
          </p>
        ) : null}
        <div className="formulario-profissional__grade">
          <Selecao
            id="profissional-tipo"
            rotulo="Tipo"
            valor={dados.tipo}
            erro={erros.tipo}
            opcoes={TIPOS_PROFISSIONAL}
            desabilitado={editando}
            aoAlterar={(valor) => atualizar("tipo", valor)}
          />
          <Campo
            id="profissional-nome"
            rotulo="Nome"
            valor={dados.nome}
            erro={erros.nome}
            aoAlterar={(valor) => atualizar("nome", valor)}
          />
          <Campo
            id="profissional-registro"
            rotulo="CRM"
            valor={dados.registroProfissional}
            erro={erros.registroProfissional}
            dica="CRM-MG 12345"
            aoAlterar={(valor) => atualizar("registroProfissional", valor)}
          />
          {dados.tipo === "ESPECIALISTA" ? (
            <Selecao
              id="profissional-especialidade"
              rotulo="Especialidade"
              valor={dados.especialidade}
              erro={erros.especialidade}
              opcoes={ESPECIALIDADES}
              textoVazio="Selecione"
              aoAlterar={(valor) => atualizar("especialidade", valor)}
            />
          ) : null}
          {dados.tipo === "CIRURGIAO" ? (
            <Campo
              id="profissional-area"
              rotulo="Área cirúrgica"
              valor={dados.areaCirurgica}
              erro={erros.areaCirurgica}
              aoAlterar={(valor) => atualizar("areaCirurgica", valor)}
            />
          ) : null}
          <Campo
            id="profissional-telefone"
            rotulo="Telefone"
            valor={dados.telefone}
            erro={erros.telefone}
            modoEntrada="tel"
            aoAlterar={(valor) => atualizar("telefone", formatarTelefone(valor))}
          />
          <Campo
            id="profissional-email"
            rotulo="E-mail"
            tipo="email"
            valor={dados.email}
            erro={erros.email}
            largo
            aoAlterar={(valor) => atualizar("email", valor)}
          />
        </div>
        <div className="formulario-profissional__acoes">
          <button type="button" className="formulario-profissional__cancelar" onClick={aoCancelar} disabled={enviando}>
            Cancelar
          </button>
          <button type="submit" className="formulario-profissional__salvar" disabled={enviando}>
            {enviando ? "Salvando..." : editando ? "Salvar alterações" : "Cadastrar"}
          </button>
        </div>
      </form>
    </div>
  );
}

function Campo({ id, rotulo, tipo = "text", valor, erro, aoAlterar, largo = false, modoEntrada, dica }) {
  const idErro = `${id}-erro`;
  return (
    <label
      className={
        largo
          ? "formulario-profissional__campo formulario-profissional__campo--largo"
          : "formulario-profissional__campo"
      }
      htmlFor={id}
    >
      <span>{rotulo}</span>
      <input
        id={id}
        name={id}
        type={tipo}
        value={valor}
        placeholder={dica}
        inputMode={modoEntrada}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      />
      {erro ? (
        <small id={idErro} className="formulario-profissional__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}

function Selecao({ id, rotulo, valor, erro, opcoes, textoVazio, desabilitado = false, aoAlterar }) {
  const idErro = `${id}-erro`;
  return (
    <label className="formulario-profissional__campo" htmlFor={id}>
      <span>{rotulo}</span>
      <select
        id={id}
        value={valor}
        disabled={desabilitado}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      >
        {textoVazio ? <option value="">{textoVazio}</option> : null}
        {Object.entries(opcoes).map(([chave, texto]) => (
          <option key={chave} value={chave}>
            {texto}
          </option>
        ))}
      </select>
      {erro ? (
        <small id={idErro} className="formulario-profissional__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}
