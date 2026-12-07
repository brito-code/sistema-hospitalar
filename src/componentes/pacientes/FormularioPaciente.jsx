import { useEffect, useState } from "react";
import { mensagemDeErro } from "../../servicos/api";
import {
  cpfValido,
  digitos,
  emailValido,
  formatarCep,
  formatarCpf,
  formatarTelefone,
  UFS,
} from "./formatoPaciente";
import "./FormularioPaciente.css";

const FORMULARIO_VAZIO = {
  nome: "",
  cpf: "",
  dataNascimento: "",
  telefone: "",
  email: "",
  logradouro: "",
  numero: "",
  complemento: "",
  bairro: "",
  cidade: "",
  uf: "MG",
  cep: "",
};

function dataNascimentoValida(valor) {
  if (!valor) return false;
  const nascimento = new Date(`${valor}T00:00:00`);
  if (Number.isNaN(nascimento.getTime())) return false;
  const hoje = new Date();
  hoje.setHours(0, 0, 0, 0);
  const limite = new Date("1900-01-01T00:00:00");
  return nascimento >= limite && nascimento <= hoje;
}

function dadosIniciais(paciente) {
  if (!paciente) return FORMULARIO_VAZIO;
  const endereco = paciente.endereco ?? {};
  return {
    nome: paciente.nome ?? "",
    cpf: paciente.cpf ?? "",
    dataNascimento: paciente.dataNascimento ?? "",
    telefone: paciente.telefone ?? "",
    email: paciente.email ?? "",
    logradouro: endereco.logradouro ?? "",
    numero: endereco.numero ?? "",
    complemento: endereco.complemento ?? "",
    bairro: endereco.bairro ?? "",
    cidade: endereco.cidade ?? "",
    uf: endereco.uf || "MG",
    cep: endereco.cep ?? "",
  };
}

export default function FormularioPaciente({ paciente, pacientes, aoSalvar, aoCancelar }) {
  const [dados, setDados] = useState(() => dadosIniciais(paciente));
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
    const cpf = digitos(dados.cpf);
    const telefone = digitos(dados.telefone);
    const outros = pacientes.filter((item) => item.id !== paciente?.id);

    if (nome.length < 3) encontrados.nome = "Informe o nome completo do paciente.";
    if (!cpfValido(dados.cpf)) encontrados.cpf = "Informe um CPF válido.";
    else if (outros.some((item) => digitos(item.cpf) === cpf)) {
      encontrados.cpf = "Já existe um paciente com este CPF.";
    }
    if (!dataNascimentoValida(dados.dataNascimento)) {
      encontrados.dataNascimento = "Informe uma data de nascimento válida.";
    }
    if (telefone.length < 10) encontrados.telefone = "Informe um telefone com DDD.";
    if (!emailValido(email)) encontrados.email = "Informe um e-mail válido.";
    else if (outros.some((item) => String(item.email).trim().toLowerCase() === email)) {
      encontrados.email = "Já existe um paciente com este e-mail.";
    }
    if (dados.logradouro.trim().length < 3) encontrados.logradouro = "Informe a rua ou avenida.";
    if (!dados.numero.trim()) encontrados.numero = "Informe o número.";
    if (!dados.bairro.trim()) encontrados.bairro = "Informe o bairro.";
    if (!dados.cidade.trim()) encontrados.cidade = "Informe a cidade.";
    if (!UFS.includes(dados.uf)) encontrados.uf = "Selecione a UF.";
    if (digitos(dados.cep).length !== 8) encontrados.cep = "Informe o CEP com 8 dígitos.";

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
        nome: dados.nome.trim(),
        cpf: formatarCpf(dados.cpf),
        dataNascimento: dados.dataNascimento,
        telefone: formatarTelefone(dados.telefone),
        email: dados.email.trim().toLowerCase(),
        endereco: {
          logradouro: dados.logradouro.trim(),
          numero: dados.numero.trim(),
          complemento: dados.complemento.trim(),
          bairro: dados.bairro.trim(),
          cidade: dados.cidade.trim(),
          uf: dados.uf,
          cep: formatarCep(dados.cep),
        },
      });
    } catch (erro) {
      setErroEnvio(mensagemDeErro(erro));
      setEnviando(false);
    }
  }

  const editando = Boolean(paciente);

  function fecharSeFundo(evento) {
    if (evento.target === evento.currentTarget) aoCancelar();
  }

  return (
    <div
      className="formulario-paciente-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="formulario-paciente-titulo"
      onClick={fecharSeFundo}
    >
      <form className="formulario-paciente" onSubmit={enviar} noValidate aria-busy={enviando}>
        <div className="formulario-paciente__cabecalho">
          <h2 id="formulario-paciente-titulo">{editando ? "Editar paciente" : "Cadastrar paciente"}</h2>
          <p>Preencha os dados de identificação, contato e endereço.</p>
        </div>
        {erroEnvio ? (
          <p className="erro-api" role="alert">
            {erroEnvio}
          </p>
        ) : null}
        <div className="formulario-paciente__grade">
          <Campo id="paciente-nome" rotulo="Nome" valor={dados.nome} erro={erros.nome} aoAlterar={(valor) => atualizar("nome", valor)} />
          <Campo
            id="paciente-cpf"
            rotulo="CPF"
            valor={dados.cpf}
            erro={erros.cpf}
            modoEntrada="numeric"
            aoAlterar={(valor) => atualizar("cpf", formatarCpf(valor))}
          />
          <Campo
            id="paciente-nascimento"
            rotulo="Data de nascimento"
            tipo="date"
            valor={dados.dataNascimento}
            erro={erros.dataNascimento}
            aoAlterar={(valor) => atualizar("dataNascimento", valor)}
          />
          <Campo
            id="paciente-telefone"
            rotulo="Telefone"
            valor={dados.telefone}
            erro={erros.telefone}
            modoEntrada="tel"
            aoAlterar={(valor) => atualizar("telefone", formatarTelefone(valor))}
          />
          <Campo
            id="paciente-email"
            rotulo="E-mail"
            tipo="email"
            valor={dados.email}
            erro={erros.email}
            largo
            aoAlterar={(valor) => atualizar("email", valor)}
          />
          <Campo
            id="paciente-logradouro"
            rotulo="Logradouro"
            valor={dados.logradouro}
            erro={erros.logradouro}
            largo
            aoAlterar={(valor) => atualizar("logradouro", valor)}
          />
          <Campo id="paciente-numero" rotulo="Número" valor={dados.numero} erro={erros.numero} aoAlterar={(valor) => atualizar("numero", valor)} />
          <Campo
            id="paciente-complemento"
            rotulo="Complemento (opcional)"
            valor={dados.complemento}
            aoAlterar={(valor) => atualizar("complemento", valor)}
          />
          <Campo id="paciente-bairro" rotulo="Bairro" valor={dados.bairro} erro={erros.bairro} aoAlterar={(valor) => atualizar("bairro", valor)} />
          <Campo id="paciente-cidade" rotulo="Cidade" valor={dados.cidade} erro={erros.cidade} aoAlterar={(valor) => atualizar("cidade", valor)} />
          <label className="formulario-paciente__campo" htmlFor="paciente-uf">
            <span>UF</span>
            <select
              id="paciente-uf"
              value={dados.uf}
              aria-invalid={erros.uf ? "true" : "false"}
              onChange={(evento) => atualizar("uf", evento.target.value)}
            >
              {UFS.map((uf) => (
                <option key={uf} value={uf}>
                  {uf}
                </option>
              ))}
            </select>
            {erros.uf ? <small className="formulario-paciente__erro">{erros.uf}</small> : null}
          </label>
          <Campo
            id="paciente-cep"
            rotulo="CEP"
            valor={dados.cep}
            erro={erros.cep}
            modoEntrada="numeric"
            aoAlterar={(valor) => atualizar("cep", formatarCep(valor))}
          />
        </div>
        <div className="formulario-paciente__acoes">
          <button type="button" className="formulario-paciente__cancelar" onClick={aoCancelar} disabled={enviando}>
            Cancelar
          </button>
          <button type="submit" className="formulario-paciente__salvar" disabled={enviando}>
            {enviando ? "Salvando..." : editando ? "Salvar alterações" : "Cadastrar"}
          </button>
        </div>
      </form>
    </div>
  );
}

function Campo({ id, rotulo, tipo = "text", valor, erro, aoAlterar, largo = false, modoEntrada }) {
  const idErro = `${id}-erro`;
  return (
    <label className={largo ? "formulario-paciente__campo formulario-paciente__campo--largo" : "formulario-paciente__campo"} htmlFor={id}>
      <span>{rotulo}</span>
      <input
        id={id}
        name={id}
        type={tipo}
        value={valor}
        inputMode={modoEntrada}
        aria-invalid={erro ? "true" : "false"}
        aria-describedby={erro ? idErro : undefined}
        onChange={(evento) => aoAlterar(evento.target.value)}
      />
      {erro ? (
        <small id={idErro} className="formulario-paciente__erro" role="alert">
          {erro}
        </small>
      ) : null}
    </label>
  );
}
