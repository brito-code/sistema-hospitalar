import { useEffect, useMemo, useState } from "react";
import AlertasPendentes from "../componentes/painel/AlertasPendentes";
import CartoesResumo from "../componentes/painel/CartoesResumo";
import ConsultasDoDia from "../componentes/painel/ConsultasDoDia";
import { AtendimentosPorModalidade, AtendimentosPorProfissional } from "../componentes/painel/IndicadoresAtendimento";
import OcupacaoQuartos from "../componentes/painel/OcupacaoQuartos";
import { dataDeHoje, inicioDoMes, montarPainel } from "../componentes/painel/resumoPainel";
import { indicadoresApi, mensagemDeErro } from "../servicos/api";
import "./PaginaPainel.css";

/** Busca os quatro indicadores gerenciais da API em paralelo. */
async function buscarIndicadores(inicio, fim) {
  const [consultasRealizadas, porModalidade, ocupacaoQuartos, porProfissional] = await Promise.all([
    indicadoresApi.consultasRealizadas(inicio, fim),
    indicadoresApi.atendimentosPorModalidade(inicio, fim),
    indicadoresApi.ocupacaoQuartos(),
    indicadoresApi.atendimentosPorProfissional(inicio, fim),
  ]);
  return { consultasRealizadas, porModalidade, ocupacaoQuartos, porProfissional };
}

export default function PaginaPainel({
  pacientes = [],
  profissionais = [],
  consultas = [],
  quartos = [],
  internacoes = [],
  dadosProntos = false,
  ativa = false,
  versao = 0,
}) {
  const hoje = dataDeHoje();
  const [inicio, setInicio] = useState(inicioDoMes());
  const [fim, setFim] = useState(hoje);
  const [tentativa, setTentativa] = useState(0);
  const [resultado, setResultado] = useState({ chave: "", dados: null, erro: "" });

  const periodoValido = Boolean(inicio && fim && inicio <= fim);
  const chave = `${inicio}|${fim}|${versao}|${tentativa}`;

  useEffect(() => {
    // Só consulta a API quando o painel está visível e o período é válido.
    if (!ativa || !periodoValido) return undefined;
    let vigente = true;
    buscarIndicadores(inicio, fim)
      .then((dados) => vigente && setResultado({ chave, dados, erro: "" }))
      .catch((erro) => vigente && setResultado((atual) => ({ ...atual, chave, erro: mensagemDeErro(erro) })));
    return () => {
      vigente = false;
    };
  }, [ativa, chave, fim, inicio, periodoValido]);

  const resumo = useMemo(
    () => montarPainel({ pacientes, profissionais, consultas, quartos, internacoes, hoje }),
    [consultas, hoje, internacoes, pacientes, profissionais, quartos],
  );

  const carregandoIndicadores = periodoValido && resultado.chave !== chave;
  const indicadores = resultado.dados;

  if (!dadosProntos) {
    return (
      <section className="pagina-painel" aria-busy="true">
        <p className="pagina-painel__carregando">Carregando o painel...</p>
      </section>
    );
  }

  return (
    <section className="pagina-painel" aria-busy={carregandoIndicadores}>
      <div className="pagina-painel__periodo">
        <label htmlFor="painel-inicio">
          Início do período
          <input id="painel-inicio" type="date" value={inicio} max={fim || undefined} onChange={(e) => setInicio(e.target.value)} />
        </label>
        <label htmlFor="painel-fim">
          Fim do período
          <input id="painel-fim" type="date" value={fim} min={inicio || undefined} onChange={(e) => setFim(e.target.value)} />
        </label>
        <button type="button" onClick={() => setTentativa((atual) => atual + 1)} disabled={carregandoIndicadores}>
          {carregandoIndicadores ? "Atualizando..." : "Atualizar indicadores"}
        </button>
        {!periodoValido ? <p className="estado-api">Informe um período em que o início não passe do fim.</p> : null}
        {carregandoIndicadores ? <p className="estado-api">Carregando indicadores da API...</p> : null}
      </div>

      {resultado.erro && !carregandoIndicadores ? (
        <div className="erro-api" role="alert">
          <p>Não foi possível carregar os indicadores: {resultado.erro}</p>
          <button type="button" onClick={() => setTentativa((atual) => atual + 1)}>
            Tentar novamente
          </button>
        </div>
      ) : null}

      <CartoesResumo
        totalPacientes={pacientes.length}
        consultasRealizadas={indicadores?.consultasRealizadas}
        ocupacaoQuartos={indicadores?.ocupacaoQuartos}
      />

      <div className="pagina-painel__grade pagina-painel__grade--igual">
        <AtendimentosPorModalidade porModalidade={indicadores?.porModalidade} />
        <AtendimentosPorProfissional porProfissional={indicadores?.porProfissional} />
      </div>

      <div className="pagina-painel__grade">
        <ConsultasDoDia consultas={resumo.consultasDeHoje} pacientes={pacientes} profissionais={profissionais} hoje={hoje} />
        <OcupacaoQuartos
          ocupacao={resumo.ocupacao}
          leitosOcupados={indicadores?.ocupacaoQuartos?.leitosOcupados ?? 0}
          leitos={indicadores?.ocupacaoQuartos?.capacidadeTotal ?? 0}
        />
      </div>
      <AlertasPendentes alertas={resumo.alertas} />
    </section>
  );
}
