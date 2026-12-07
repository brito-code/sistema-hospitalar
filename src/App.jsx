import { useCallback, useEffect, useState } from "react";
import BarraLateral from "./componentes/comum/BarraLateral";
import Cabecalho from "./componentes/comum/Cabecalho";
import { ITENS_NAVEGACAO } from "./componentes/comum/navegacao";
import PaginaCirurgias from "./paginas/PaginaCirurgias";
import PaginaConsultas from "./paginas/PaginaConsultas";
import PaginaEmergencias from "./paginas/PaginaEmergencias";
import PaginaPacientes from "./paginas/PaginaPacientes";
import PaginaPainel from "./paginas/PaginaPainel";
import PaginaProfissionais from "./paginas/PaginaProfissionais";
import PaginaQuartos from "./paginas/PaginaQuartos";
import { carregarRegistros, mensagemDeErro } from "./servicos/api";

const PAGINAS = {
  painel: PaginaPainel,
  pacientes: PaginaPacientes,
  profissionais: PaginaProfissionais,
  consultas: PaginaConsultas,
  emergencias: PaginaEmergencias,
  cirurgias: PaginaCirurgias,
  quartos: PaginaQuartos,
};

const REGISTROS_VAZIOS = { pacientes: [], profissionais: [], consultas: [], quartos: [], internacoes: [] };

export default function App() {
  const [paginaAtiva, setPaginaAtiva] = useState("pacientes");
  const [registros, setRegistros] = useState(REGISTROS_VAZIOS);
  const [carregando, setCarregando] = useState(true);
  const [erroCarga, setErroCarga] = useState("");
  const [dadosProntos, setDadosProntos] = useState(false);
  const [versao, setVersao] = useState(0);

  /**
   * Busca de novo na API as coleções indicadas (todas, se nenhuma for informada).
   * As telas chamam depois de cada gravação, porque a API recalcula situação de quarto,
   * status de consulta etc. Lança o erro para a tela que chamou poder exibi-lo.
   */
  const recarregar = useCallback(async (nomes) => {
    const lidos = await carregarRegistros(nomes);
    setRegistros((atuais) => ({ ...atuais, ...lidos }));
    setVersao((atual) => atual + 1);
    return lidos;
  }, []);

  const carregarTudo = useCallback(async () => {
    setCarregando(true);
    setErroCarga("");
    try {
      await recarregar();
      setDadosProntos(true);
    } catch (erro) {
      setErroCarga(mensagemDeErro(erro));
    } finally {
      setCarregando(false);
    }
  }, [recarregar]);

  useEffect(() => {
    // Carga inicial: busca as coleções na API assim que a aplicação abre.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    carregarTudo();
  }, [carregarTudo]);

  const itemAtual = ITENS_NAVEGACAO.find((item) => item.id === paginaAtiva) ?? ITENS_NAVEGACAO[0];

  return (
    <div className="aplicacao">
      <BarraLateral itens={ITENS_NAVEGACAO} paginaAtiva={itemAtual.id} aoNavegar={setPaginaAtiva} />
      <div className="aplicacao__principal">
        <Cabecalho titulo={itemAtual.titulo} resumo={itemAtual.resumo} />
        <main className="aplicacao__conteudo">
          {erroCarga ? (
            <div className="aplicacao__erro" role="alert">
              <div>
                <strong>Não foi possível carregar os dados da API.</strong>
                <p>{erroCarga}</p>
              </div>
              <button type="button" onClick={carregarTudo} disabled={carregando}>
                {carregando ? "Tentando..." : "Tentar novamente"}
              </button>
            </div>
          ) : null}
          {ITENS_NAVEGACAO.map((item) => {
            const Pagina = PAGINAS[item.id];
            return (
              <div key={item.id} hidden={item.id !== itemAtual.id}>
                <Pagina
                  {...registros}
                  carregando={carregando}
                  dadosProntos={dadosProntos}
                  ativa={item.id === itemAtual.id}
                  versao={versao}
                  aoRecarregar={recarregar}
                />
              </div>
            );
          })}
        </main>
      </div>
    </div>
  );
}
