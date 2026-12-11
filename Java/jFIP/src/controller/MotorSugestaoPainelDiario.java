package controller;

import dao.RecursosDAO;
import model.ContaSaldo;
import model.EstrategiaExecucao;
import model.HistoricoDecisaoPagamento;
import model.ModoPagamento;
import model.Recursos;
import model.SugestaoLiquidacao;
import utilitarios.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;

/**
 * Motor de inteligência do Painel Diário.
 * Analisa títulos a pagar do dia, saldos por conta, histórico de decisões
 * e gera sugestões de liquidação com estratégia, justificativa e score de confiança.
 *
 * Regras de decisão (conforme conversa com Gemini):
 * 1. PREFERENCIAL_COBRE: Conta preferencial tem saldo à pagar nela
 * 2. OUTRA_CONTA_COBRE: Preferencial sem saldo, outra cobre integral à pagar na outra
 * 3. PREFERENCIAL_PARCIAL_COMPLEMENTO: Preferencial parcial + outra cobre diferença à transferir + pagar na preferencial
 * 4. PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL: Preferencial parcial, outra cobre integral à pagar na outra (evita transferência)
 * 5. SALDO_INSUFICIENTE_TOTAL: Nenhuma conta cobre à ALERTA
 * 6. SEM_CONTA_PREFERENCIAL: Sem preferência à sugerir conta com maior saldo livre
 *
 * Aprendizado: frequência simples (contagem) de decisões passadas por (fornecedor, conta, modo)
 *
 * @author Carlos (Hermes)
 */
public class MotorSugestaoPainelDiario {

    private static final Logger LOG = Logger.getLogger(MotorSugestaoPainelDiario.class.getName());
    private static final DateTimeFormatter FMT_DATA = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FMT_DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // DAOs
    private final RecursosDAO recursosDAO;

    // Cache de histórico de decisões (carregado sob demanda)
    private List<HistoricoDecisaoPagamento> historicoDecisoes = new ArrayList<>();
    private boolean historicoCarregado = false;

    // Mapa de preferências aprendidas: chave = "clifor|conta|modo" à contagem
    private final Map<String, Integer> preferenciasFornecedor = new HashMap<>();
    // Mapa de preferências de complemento: chave = "contaOrigem|contaDestino|modo" à contagem
    private final Map<String, Integer> preferenciasComplemento = new HashMap<>();
    // Modo mais usado por conta
    private final Map<String, ModoPagamento> modoMaisUsadoPorConta = new HashMap<>();

    public MotorSugestaoPainelDiario() throws SQLException, ClassNotFoundException {
        this.recursosDAO = new RecursosDAO();
    }

    /**
     * Gera sugestões de liquidação para todos os títulos a pagar do dia informado.
     * Retorna lista ordenada por: prioridade da estratégia, vencimento, valor (maior primeiro).
     */
    public List<SugestaoLiquidacao> gerarSugestoesDoDia(LocalDate dataReferencia) {
        List<SugestaoLiquidacao> sugestoes = new ArrayList<>();

        //System.out.println("[DEBUG] gerarSugestoesDoDia: dataReferencia=" + dataReferencia);

        try {
            // 1. Buscar títulos a pagar do dia PRIMEIRO (rápido, mostra resultado imediato)
            List<SugestaoLiquidacao> titulosDoDia = buscarTitulosAPagarDoDia(dataReferencia);

            //System.out.println("[DEBUG] gerarSugestoesDoDia: titulosDoDia size=" + titulosDoDia.size());

            // 2. Carregar saldos consolidados por conta (pesado, roda em background)
            List<ContaSaldo> contas = carregarSaldosContas(dataReferencia);

            // 3. Carregar histórico de decisões para aprendizado
            carregarHistoricoDecisoes();

            // 4. Para cada título, gerar sugestão inteligente
            for (SugestaoLiquidacao titulo : titulosDoDia) {
                SugestaoLiquidacao sugestao = processarTitulo(titulo, contas);
                sugestoes.add(sugestao);
            }

            // 5. Ordenar: estratégia (prioridade), vencimento, valor decrescente
            sugestoes.sort(Comparator
                    .comparingInt((SugestaoLiquidacao s) -> s.getEstrategia() != null ? s.getEstrategia().getPrioridade() : 99)
                    .thenComparing(SugestaoLiquidacao::getDtVencimento, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparingDouble(SugestaoLiquidacao::getValorTitulo).reversed());

        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Erro ao gerar sugestões do dia", e);
            JOptionPane.showMessageDialog(null, "Erro ao gerar sugestões inteligentes: " + e.getMessage());
        }

        return sugestoes;
    }

    /**
     * Processa um único título e determina a melhor estratégia de pagamento.
     */
    private SugestaoLiquidacao processarTitulo(SugestaoLiquidacao titulo, List<ContaSaldo> contas) {
        // 1. Determinar conta preferencial (do cadastro do fornecedor ou aprendida)
        definirContaPreferencial(titulo, contas);

        // 2. Encontrar conta pagadora ideal baseada em saldos e estratégias
        ContaSaldo contaPagadora = selecionarContaPagadora(titulo, contas);

        // 3. Definir estratégia e montar sugestão completa
        montarSugestaoCompleta(titulo, contaPagadora, contas);

        // 4. Calcular score de confiança baseado em histórico
        calcularScoreConfianca(titulo);

        return titulo;
    }

    /**
     * Define a conta preferencial para o título.
     * Prioridade: 1) preferência aprendida do histórico, 2) Conta do grupo "Contas a Pagar" com maior uso, 3) Primeira conta disponível
     */
    private void definirContaPreferencial(SugestaoLiquidacao titulo, List<ContaSaldo> contas) {
        String clifor = titulo.getCliforCodigo();

        // Tentar preferência aprendida do histórico
        String melhorChave = null;
        int melhorContagem = 0;
        for (Map.Entry<String, Integer> entry : preferenciasFornecedor.entrySet()) {
            String[] partes = entry.getKey().split("[|]");
            if (partes.length >= 2 && partes[0].equals(clifor) && entry.getValue() > melhorContagem) {
                melhorContagem = entry.getValue();
                melhorChave = entry.getKey();
            }
        }

        if (melhorChave != null) {
            String[] partesChave = melhorChave.split("[|]");
            String contaId = partesChave[1];
            String modoStr = partesChave.length > 2 ? partesChave[2] : "";

            ContaSaldo conta = buscarContaPorCodigo(contas, contaId);
            if (conta != null && conta.podeCobrir(titulo.getValorTitulo())) {
                titulo.setContaPreferencialId(conta.getCodigo());
                titulo.setContaPreferencialNome(conta.getNomeExibicao());
                titulo.setSaldoContaPreferencial(conta.getSaldoLivreProjetado());
                titulo.setModoPreferencial(ModoPagamento.fromCodigo(modoStr));
                titulo.setEhPreferenciaAprendida(true);
                titulo.setVezesUsadaHistorico(melhorContagem);
                return;
            }
        }

        // Fallback: conta do grupo "Contas a Pagar" ou "Bancos" com MAIOR saldo disponÃ­vel
        ContaSaldo melhorGrupo = null;
        double melhorSaldoGrupo = -1;
        for (ContaSaldo c : contas) {
            if (("Contas a Pagar".equals(c.getNomeGrupo()) || "Bancos".equals(c.getNomeGrupo()) || "Caixas".equals(c.getNomeGrupo()))
                    && c.podeCobrir(titulo.getValorTitulo())) {
                double disp = c.getDisponivelParaPagamento();
                if (disp > melhorSaldoGrupo) {
                    melhorSaldoGrupo = disp;
                    melhorGrupo = c;
                }
            }
        }
        if (melhorGrupo != null) {
            titulo.setContaPreferencialId(melhorGrupo.getCodigo());
            titulo.setContaPreferencialNome(melhorGrupo.getNomeExibicao());
            titulo.setSaldoContaPreferencial(melhorGrupo.getSaldoLivreProjetado());
            titulo.setModoPreferencial(melhorGrupo.getModoMaisUsado());
            return;
        }

        // Conta com MAIOR saldo disponÃ­vel (qualquer grupo)
        ContaSaldo melhorGeral = null;
        double melhorSaldoGeral = -1;
        for (ContaSaldo c : contas) {
            if (c.podeCobrir(titulo.getValorTitulo())) {
                double disp = c.getDisponivelParaPagamento();
                if (disp > melhorSaldoGeral) {
                    melhorSaldoGeral = disp;
                    melhorGeral = c;
                }
            }
        }
        if (melhorGeral != null) {
            titulo.setContaPreferencialId(melhorGeral.getCodigo());
            titulo.setContaPreferencialNome(melhorGeral.getNomeExibicao());
            titulo.setSaldoContaPreferencial(melhorGeral.getSaldoLivreProjetado());
            titulo.setModoPreferencial(melhorGeral.getModoMaisUsado());
            return;
        }

        // Sem conta com saldo - marcar como indefinida
        titulo.setContaPreferencialId("");
        titulo.setContaPreferencialNome("NENHUMA COM SALDO");
        titulo.setSaldoContaPreferencial(0);
        titulo.setModoPreferencial(ModoPagamento.PIX);
    }

    /**
     * Seleciona a melhor conta pagadora aplicando as 6 regras de decisão.
     */
    private ContaSaldo selecionarContaPagadora(SugestaoLiquidacao titulo, List<ContaSaldo> contas) {
        String prefId = titulo.getContaPreferencialId();
        double valor = titulo.getValorTitulo();
        ContaSaldo contaPref = buscarContaPorCodigo(contas, prefId);

        // REGRA 1: PREFERENCIAL_COBRE - Preferencial tem saldo suficiente
        boolean podeCobrirPref = (contaPref != null && contaPref.podeCobrir(valor));
        if (podeCobrirPref) {
            titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_COBRE);
            titulo.setJustificativa("Conta preferencial (" + contaPref.getNomeCurto() +
                    ") tem saldo livre de R$ " + String.format("%,.2f", contaPref.getSaldoLivreProjetado()) +
                    " à cobre o título de R$ " + String.format("%,.2f", valor) + " integralmente.");
            return contaPref;
        }

        // REGRA 2: OUTRA_CONTA_COBRE - Outra conta cobre integral, preferencial não
        ContaSaldo melhorOutra = null;
        double melhorSaldo = -1;
        for (ContaSaldo c : contas) {
            if (!c.getCodigo().equals(prefId) && c.podeCobrir(valor)) {
                double disp = c.getDisponivelParaPagamento();
                if (disp > melhorSaldo) {
                    melhorSaldo = disp;
                    melhorOutra = c;
                }
            }
        }

        if (melhorOutra != null) {
            if (contaPref != null) {
                titulo.setEstrategia(EstrategiaExecucao.OUTRA_CONTA_COBRE);
                titulo.setJustificativa("Conta preferencial (" + contaPref.getNomeCurto() +
                        ") tem saldo insuficiente (R$ " + String.format("%,.2f", contaPref.getSaldoLivreProjetado()) +
                        "). Conta " + melhorOutra.getNomeCurto() + " cobre integral (R$ " +
                        String.format("%,.2f", melhorOutra.getDisponivelParaPagamento()) + ").");
            } else {
                titulo.setEstrategia(EstrategiaExecucao.SEM_CONTA_PREFERENCIAL);
                titulo.setJustificativa("Sem conta preferencial definida ou sem saldo. " +
                        melhorOutra.getNomeCurto() + " tem melhor saldo livre (R$ " +
                        String.format("%,.2f", melhorOutra.getDisponivelParaPagamento()) + ").");
            }
            return melhorOutra;
        }

        // REGRA 3: PREFERENCIAL_PARCIAL_COMPLEMENTO - Preferencial parcial + outra cobre diferença
        if (contaPref != null && contaPref.getSaldoLivreProjetado() > 0) {
            double faltante = valor - contaPref.getSaldoLivreProjetado();
            ContaSaldo contaComplemento = null;
            for (ContaSaldo c : contas) {
                if (!c.getCodigo().equals(prefId) && c.podeCobrir(faltante)) {
                    contaComplemento = c;
                    break;
                }
            }

            if (contaComplemento != null) {
                titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_PARCIAL_COMPLEMENTO);
                titulo.setJustificativa("Conta preferencial (" + contaPref.getNomeCurto() +
                        ") tem R$ " + String.format("%,.2f", contaPref.getSaldoLivreProjetado()) +
                        ". Transferir R$ " + String.format("%,.2f", faltante) +
                        " de " + contaComplemento.getNomeCurto() + " à pagar na preferencial.");

                // Guardar info do complemento para montar sugestão completa
                titulo.setContaComplementoId(contaComplemento.getCodigo());
                titulo.setContaComplementoNome(contaComplemento.getNomeExibicao());
                titulo.setValorComplemento(faltante);
                titulo.setModoComplemento(ModoPagamento.TRANSFERENCIA);
                return contaPref; // A conta pagadora final é a preferencial (após transferência)
            }
        }

        // REGRA 4: PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL - Preferencial parcial, outra cobre integral (evita transferência)
        if (contaPref != null && contaPref.getSaldoLivreProjetado() > 0) {
            for (ContaSaldo c : contas) {
                if (!c.getCodigo().equals(prefId) && c.podeCobrir(valor)) {
                    titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL);
                    titulo.setJustificativa("Conta preferencial (" + contaPref.getNomeCurto() +
                            ") tem apenas R$ " + String.format("%,.2f", contaPref.getSaldoLivreProjetado()) +
                            ". " + c.getNomeCurto() + " cobre integral (R$ " +
                            String.format("%,.2f", c.getDisponivelParaPagamento()) +
                            ") à pagar direto na outra (evita transferência).");
                    return c;
                }
            }
        }

        // REGRA 5: SALDO_INSUFICIENTE_TOTAL - Nenhuma conta cobre
        double maxDisponivel = 0;
        ContaSaldo contaMax = null;
        for (ContaSaldo c : contas) {
            double disp = c.getDisponivelParaPagamento();
            if (disp > maxDisponivel) {
                maxDisponivel = disp;
                contaMax = c;
            }
        }
        titulo.setEstrategia(EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL);
        if (contaMax != null) {
            titulo.setJustificativa("ALERTA: Saldo total insuficiente! Melhor conta (" +
                    contaMax.getNomeCurto() + ") tem apenas R$ " +
                    String.format("%,.2f", maxDisponivel) +
                    ". título: R$ " + String.format("%,.2f", valor) +
                    ". Faltam R$ " + String.format("%,.2f", valor - maxDisponivel) +
                    ". Providenciar recurso ou negociar vencimento.");
        } else {
            titulo.setJustificativa("ALERTA: Nenhuma conta com saldo disponível! título: R$ " +
                    String.format("%,.2f", valor) + ". Providenciar recurso urgente.");
        }
        return contaMax; // pode ser null
    }

    /**
     * Monta a sugestão completa com todos os campos preenchidos.
     */
    private void montarSugestaoCompleta(SugestaoLiquidacao titulo, ContaSaldo contaPagadora, List<ContaSaldo> contas) {
        if (contaPagadora != null) {
            titulo.setContaPagadoraId(contaPagadora.getCodigo());
            titulo.setContaPagadoraNome(contaPagadora.getNomeExibicao());
            titulo.setSaldoContaPagadora(contaPagadora.getSaldoLivreProjetado());
            titulo.setModoEfetivo(contaPagadora.getModoMaisUsado());
        }

        // Se há complemento já definido na REGRA 3, modo da conta pagadora permanece o da preferencial
        if (titulo.getValorComplemento() > 0 && titulo.getContaComplementoId() != null) {
            ContaSaldo contaComp = buscarContaPorCodigo(contas, titulo.getContaComplementoId());
            if (contaComp != null) {
                titulo.setModoComplemento(contaComp.getModoMaisUsado());
            }
        }
    }

    /**
     * Calcula score de confiança (0.0 a 1.0) baseado em histórico.
     */
    private void calcularScoreConfianca(SugestaoLiquidacao titulo) {
        double score = 0.5; // base

        // Bonus se preferência é aprendida e usada frequentemente
        if (titulo.isEhPreferenciaAprendida()) {
            int vezes = titulo.getVezesUsadaHistorico();
            if (vezes >= 10) score += 0.3;
            else if (vezes >= 5) score += 0.2;
            else if (vezes >= 3) score += 0.1;
            else score += 0.05;
        }

        // Bonus por estratégia mais segura
        if (titulo.getEstrategia() != null) {
            switch (titulo.getEstrategia()) {
                case PREFERENCIAL_COBRE -> score += 0.2;
                case OUTRA_CONTA_COBRE -> score += 0.15;
                case PREFERENCIAL_PARCIAL_COMPLEMENTO -> score += 0.1;
                case PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL -> score += 0.1;
                case SEM_CONTA_PREFERENCIAL -> score += 0.05;
                case SALDO_INSUFICIENTE_TOTAL -> score -= 0.3;
            }
        }

        // Penalidade se valor alto relative ao saldo
        if (titulo.getSaldoContaPagadora() > 0) {
            double ratio = titulo.getValorTitulo() / titulo.getSaldoContaPagadora();
            if (ratio > 0.8) score -= 0.1; // usa >80% do saldo
            if (ratio > 1.0) score -= 0.2; // precisa de complemento
        }

        // Limitar entre 0 e 1
        titulo.setScoreConfianca(Math.max(0.0, Math.min(1.0, score)));
    }

    /**
     * Carrega saldos consolidados de todas as contas (recursos) para a data de referência.
     * Usa Conexao.faz_conexao() estático do jFIP.
     */
    private List<ContaSaldo> carregarSaldosContas(LocalDate dataRef) throws SQLException {
        List<ContaSaldo> contas = new ArrayList<>();
        String dataRefStr = dataRef.format(FMT_DATA);

        try (Connection conn = Conexao.faz_conexao()) {

            // Query base: recursos + gpprincipal + vsaldos (saldo atual) + projeções
            String sql = """
                SELECT r.codigo, r.nomebco, r.agencia, r.fluxo, r.limite,
                       g.cod_Geral as grupo_cod, g.nome_C as grupo_nome,
                       COALESCE(v.saldos, 0) as saldo_atual
                FROM tbrecursos r
                LEFT JOIN gpprincipal g ON r.fk_gpprinc = g.cod_Geral
                LEFT JOIN vsaldos v ON v.recurso = r.codigo
                WHERE r.status = 'A'
                ORDER BY r.codigo
                """;

            try (PreparedStatement stmt = conn.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    ContaSaldo cs = new ContaSaldo();
                    cs.setCodigo(rs.getString("codigo"));
                    cs.setNomeBanco(rs.getString("nomebco"));
                    cs.setAgencia(rs.getString("agencia"));
                    cs.setFluxo(rs.getString("fluxo"));
                    cs.setLimite(rs.getDouble("limite"));
                    cs.setGrupoPrincipal(rs.getString("grupo_cod"));
                    cs.setNomeGrupo(rs.getString("grupo_nome"));
                    cs.setSaldoAtual(rs.getDouble("saldo_atual"));
                    cs.setSaldoProjetadoHoje(rs.getDouble("saldo_atual")); // será ajustado abaixo
                    contas.add(cs);
                }
            }

            // Calcular projeções: compromissos e recebimentos próximos 7 dias
            calcularProjecoes7Dias(conn, contas, dataRef);

            // Ajustar saldo projetado hoje (saldo atual + movimentos de hoje já baixados)
            ajustarSaldoProjetadoHoje(conn, contas, dataRef);

            // Calcular saldo livre projetado
            for (ContaSaldo cs : contas) {
                cs.setSaldoLivreProjetado(cs.getSaldoProjetadoHoje() - cs.getTotalCompromissos7dias() + cs.getTotalRecebimentos7dias());
            }

            // Aplicar modos aprendidos do histórico as contas
            for (ContaSaldo cs : contas) {
                ModoPagamento modoAprendido = modoMaisUsadoPorConta.get(cs.getCodigo());
                if (modoAprendido != null) {
                    cs.setModoMaisUsado(modoAprendido);
                }
            }

        } // auto-close Connection

        return contas;
    }

    /**
     * Calcula total de compromissos (saídas) e recebimentos (entradas) nos próximos 7 dias por conta.
     */
    private void calcularProjecoes7Dias(Connection conn, List<ContaSaldo> contas, LocalDate dataRef) throws SQLException {
        String dataIni = dataRef.format(FMT_DATA);
        String dataFim = dataRef.plusDays(7).format(FMT_DATA);

        // Compromissos a pagar (saídas)
        String sqlSaidas = """
            SELECT vrecurso, SUM(Valor) as total
            FROM view_movimento
            WHERE dtVcto >= ? AND dtVcto <= ?
              AND statusMov = 'AB'
              AND Prev = 'V'
              AND nome_C = 'Contas Ã  Pagar'
            GROUP BY vrecurso
            """;

        try (PreparedStatement stmt = conn.prepareStatement(sqlSaidas)) {
            stmt.setString(1, dataIni);
            stmt.setString(2, dataFim);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String rec = rs.getString("vrecurso");
                    double total = rs.getDouble("total");
                    for (ContaSaldo cs : contas) {
                        if (cs.getCodigo().equals(rec)) {
                            cs.setTotalCompromissos7dias(total);
                            break;
                        }
                    }
                }
            }
        }

        // Recebimentos a receber (entradas)
        String sqlEntradas = """
            SELECT vrecurso, SUM(Valor) as total
            FROM view_movimento
            WHERE dtVcto >= ? AND dtVcto <= ?
              AND statusMov = 'AB'
              AND Prev = 'V'
              AND nome_C = 'Contas Ã  Receber'
            GROUP BY vrecurso
            """;

        try (PreparedStatement stmt = conn.prepareStatement(sqlEntradas)) {
            stmt.setString(1, dataIni);
            stmt.setString(2, dataFim);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String rec = rs.getString("vrecurso");
                    double total = rs.getDouble("total");
                    for (ContaSaldo cs : contas) {
                        if (cs.getCodigo().equals(rec)) {
                            cs.setTotalRecebimentos7dias(total);
                            break;
                        }
                    }
                }
            }
        }
    }

    /**
     * Ajusta saldo projetado considerando movimentos de HOJE já baixados (status != 'AB').
     * Movimentos baixados hoje já saíram/entraram no saldo real (vsaldos), mas estão no view_mov.
     * O vsaldos já reflete a baixa, então saldoAtual já está correto.
     * Aqui só garantimos que não contamos duas vezes.
     */
    private void ajustarSaldoProjetadoHoje(Connection conn, List<ContaSaldo> contas, LocalDate dataRef) throws SQLException {
        String dataHoje = dataRef.format(FMT_DATA);

        // Movimentos baixados hoje (já refletidos no vsaldos)
        String sql = """
            SELECT vrecurso, SUM(CASE WHEN Prev = 'V' THEN Valor ELSE -Valor END) as ajuste
            FROM view_movimento
            WHERE dtApr = ? AND statusMov != 'AB'
            GROUP BY vrecurso
            """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, dataHoje);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String rec = rs.getString("vrecurso");
                    double ajuste = rs.getDouble("ajuste");
                    for (ContaSaldo cs : contas) {
                        if (cs.getCodigo().equals(rec)) {
                            // vsaldos já tem o saldo pós-baixa, então saldoProjetadoHoje = saldoAtual
                            // não precisa ajustar, apenas confirmar
                            cs.setSaldoProjetadoHoje(cs.getSaldoAtual());
                            break;
                        }
                    }
                }
            }
        }

        // Para contas sem movimento hoje, saldo projetado = saldo atual
        for (ContaSaldo cs : contas) {
            if (cs.getSaldoProjetadoHoje() == 0 && cs.getSaldoAtual() != 0) {
                cs.setSaldoProjetadoHoje(cs.getSaldoAtual());
            }
        }
    }

    /**
     * Busca títulos a pagar do dia (status AB, Prev=S, grupo Contas a Pagar).
     */
    private List<SugestaoLiquidacao> buscarTitulosAPagarDoDia(LocalDate dataRef) throws SQLException {
        List<SugestaoLiquidacao> titulos = new ArrayList<>();
        String dataStr = dataRef.format(FMT_DATA);

        String sql = """
                                    SELECT idMov, documento, Descr, Valor, dtVcto, clifor, vCliFor, recurso, vrecurso
                                    FROM view_movimento
                                    WHERE dtVcto <= ?
                                      AND ((nome_C = 'Contas a Pagar' AND dtApr IS NULL) OR (recurso = '0079' OR vrecurso = '2.001.003'))
                                      AND statusMov NOT IN ('PG', 'TD', 'SI')
                                    ORDER BY Valor DESC
                                    """;

        try (Connection conn = Conexao.faz_conexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            //System.out.println("[DEBUG] buscarTitulosAPagarDoDia: dataStr=" + dataStr);
            stmt.setString(1, dataStr);

            try (ResultSet rs = stmt.executeQuery()) {
                                        int count = 0;
                                        while (rs.next()) {
                                            count++;
                                            SugestaoLiquidacao s = new SugestaoLiquidacao();
                                            s.setIdMovimento(rs.getInt("idMov"));
                                            s.setDocumento(rs.getString("documento"));
                                            s.setDescricao(rs.getString("Descr"));
                                            s.setValorTitulo(rs.getDouble("Valor"));
                                            s.setDtVencimento(LocalDate.parse(rs.getString("dtVcto"), FMT_DATA));
                                            String cliforCod = rs.getString("clifor");
                                            String cliforNome = rs.getString("vCliFor");
                                            String recursoCod = rs.getString("recurso");
                                            String recursoNome = rs.getString("vrecurso");
                                            // vCliFor da view está vindo errado (classificação), buscar nome real do tbclifor
                                            String nomeRealFornecedor = buscarNomeFornecedor(conn, cliforCod);
                                            if (nomeRealFornecedor != null && !nomeRealFornecedor.trim().isEmpty()) {
                                                cliforNome = nomeRealFornecedor;
                                            }
                                            s.setCliforCodigo(cliforCod);
                                            s.setCliforNome(cliforNome);
                                            //System.out.println("[DEBUG] título idMov=" + s.getIdMovimento() + " clifor=" + cliforCod + " (" + cliforNome + ") recurso=" + recursoCod + " (" + recursoNome + ")");
                                            // Guardar recurso original do título para referência
                                            // (pode ser diferente da conta que vai pagar)
                                            titulos.add(s);
                                            //System.out.println("[DEBUG] buscarTitulosAPagarDoDia: encontrou " + count + " títulos");
                                        }
                                    }
        } // auto-close Connection and PreparedStatement

        return titulos;
    }

    /**
     * Carrega histórico de decisões de pagamento para aprendizado.
     * Como não temos tabela específica, busca no tbmovimento baixados (status != 'AB')
     * dos últimos 180 dias e infere conta pagadora pelo recurso da baixa (dtApr).
     * NOTA: Em produção, ideal ter tabela dedicada tbhistorico_pagamento.
     */
    private void carregarHistoricoDecisoes() {
        if (historicoCarregado) return;

        try (Connection conn = Conexao.faz_conexao()) {

            String dataLimite = LocalDate.now().minusDays(180).format(FMT_DATA);

            // Buscar movimentos baixados nos últimos 180 dias que eram "Contas a Pagar"
            String sql = """
                SELECT idMov, documento, Descr, Valor, dtVcto, dtApr, clifor, vCliFor,
                       recurso, vrecurso, statusMov
                FROM view_movimento
                WHERE dtApr >= ?
                  AND statusMov != 'AB'
                  AND Prev = 'V'
                  AND nome_C = 'Contas Ã  Pagar'
                ORDER BY dtApr DESC
                """;

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, dataLimite);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        HistoricoDecisaoPagamento h = new HistoricoDecisaoPagamento();
                        h.setIdMovimento(rs.getInt("idMov"));
                        h.setDocumento(rs.getString("documento"));
                        h.setCliforCodigo(rs.getString("clifor"));
                        h.setCliforNome(rs.getString("vCliFor"));
                        h.setValorPago(rs.getDouble("Valor"));
                        h.setDtVencimento(LocalDate.parse(rs.getString("dtVcto"), FMT_DATA));
                        h.setDtPagamento(LocalDate.parse(rs.getString("dtApr"), FMT_DATA));
                        h.setContaPagadoraId(rs.getString("vrecurso")); // recurso que pagou na baixa
                        h.setContaPagadoraNome(rs.getString("vrecurso")); // será resolvido depois
                        h.setModoEfetivo(inferirModoPagamento(rs.getString("vrecurso"), conn));
                        h.setEstrategiaUsada(inferirEstrategia(rs, conn));
                        h.setFoiSugestaoAutomatica(false); // histórico antigo = manual
                        h.setUsuarioResponsavel("SISTEMA");

                        historicoDecisoes.add(h);

                        // Atualizar mapas de frequência
                        String chave = h.getChavePreferencia();
                        preferenciasFornecedor.merge(chave, 1, Integer::sum);
                    } // fecha while rs.next()
            }
        }

            // Resolver nomes das contas no histórico
            resolverNomesContasHistorico(conn);

            // Calcular modo mais usado por conta
            calcularModoMaisUsadoPorConta();

            historicoCarregado = true;
            //LOG.info("histórico carregado: " + historicoDecisoes.size() + " decisões, " + preferenciasFornecedor.size() + " preferências únicas");
        } catch (SQLException e) {
            //LOG.log(Level.WARNING, "Erro ao carregar histórico (continuando sem aprendizado)", e);
        }
    }

    private ModoPagamento inferirModoPagamento(String recursoCodigo, Connection conn) {
        // Heurística simples: se recurso é banco à PIX, se é caixa é ESPÉCIE, etc.
        // Em produção, ideal ter campo modo_pagamento no movimento
        try {
            String sql = "SELECT fluxo, nomebco FROM tbrecursos WHERE codigo = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, recursoCodigo);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String fluxo = rs.getString("fluxo");
                        String banco = rs.getString("nomebco");
                        if ("S".equals(fluxo) || "A".equals(fluxo)) {
                            if (banco != null && (banco.toUpperCase().contains("CAIXA") || banco.toUpperCase().contains("ESPECIE"))) {
                                return ModoPagamento.ESPECIE;
                            }
                            return ModoPagamento.PIX; // default para bancos
                        }
                    }
                }
            }
        } catch (SQLException e) {
            // ignore
        }
        return ModoPagamento.PIX;
    }

    private EstrategiaExecucao inferirEstrategia(ResultSet rs, Connection conn) {
        // Simplificado: assumir PREFERENCIAL_COBRE para histórico
        return EstrategiaExecucao.PREFERENCIAL_COBRE;
    }

    private void resolverNomesContasHistorico(Connection conn) throws SQLException {
        String sql = "SELECT codigo, nomebco FROM tbrecursos WHERE codigo = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (HistoricoDecisaoPagamento h : historicoDecisoes) {
                stmt.setString(1, h.getContaPagadoraId());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        h.setContaPagadoraNome(rs.getString("nomebco") + " (" + h.getContaPagadoraId() + ")");
                    }
                }
            }
        }
    }

    private void calcularModoMaisUsadoPorConta() {
        Map<String, Map<ModoPagamento, Integer>> contagemPorConta = new HashMap<>();

        for (HistoricoDecisaoPagamento h : historicoDecisoes) {
            String contaId = h.getContaPagadoraId();
            ModoPagamento modo = h.getModoEfetivo();
            if (contaId != null && modo != null) {
                contagemPorConta.computeIfAbsent(contaId, k -> new HashMap<>())
                    .merge(modo, 1, Integer::sum);
            }
        }

        for (Map.Entry<String, Map<ModoPagamento, Integer>> entry : contagemPorConta.entrySet()) {
            Map<ModoPagamento, Integer> modos = entry.getValue();
            ModoPagamento maisUsado = Collections.max(modos.entrySet(), Map.Entry.comparingByValue()).getKey();
            modoMaisUsadoPorConta.put(entry.getKey(), maisUsado);
        }
    }

    /**
     * Registra uma decisão efetivada pelo usuário (após clicar "Autorizar").
     * Atualiza mapas de frequência em memória e, futuramente, persistiria em tabela dedicada.
     */
    public void registrarDecisaoEfetivada(SugestaoLiquidacao sugestao, String usuario) {
        HistoricoDecisaoPagamento h = new HistoricoDecisaoPagamento();
        h.setIdMovimento(sugestao.getIdMovimento());
        h.setDocumento(sugestao.getDocumento());
        h.setCliforCodigo(sugestao.getCliforCodigo());
        h.setCliforNome(sugestao.getCliforNome());
        h.setValorPago(sugestao.getValorTitulo());
        h.setDtVencimento(sugestao.getDtVencimento());
        h.setDtPagamento(LocalDate.now());
        h.setContaPagadoraId(sugestao.getContaPagadoraId());
        h.setContaPagadoraNome(sugestao.getContaPagadoraNome());
        h.setModoEfetivo(sugestao.getModoEfetivo());
        h.setContaComplementoId(sugestao.getContaComplementoId());
        h.setContaComplementoNome(sugestao.getContaComplementoNome());
        h.setValorComplemento(sugestao.getValorComplemento());
        h.setModoComplemento(sugestao.getModoComplemento());
        h.setEstrategiaUsada(sugestao.getEstrategia());
        h.setFoiSugestaoAutomatica(true);
        h.setUsuarioResponsavel(usuario);

        // Persistir no banco
        try (Connection conn = Conexao.faz_conexao()) {
            String sql = "INSERT INTO tbhistorico_pagamento "
                    + "(id_movimento, documento, clifor_codigo, clifor_nome, valor_pago, dt_vencimento, dt_pagamento, "
                    + "conta_pagadora_id, conta_pagadora_nome, modo_efetivo, conta_complemento_id, conta_complemento_nome, "
                    + "valor_complemento, modo_complemento, estrategia_usada, foi_sugestao_automatica, usuario_alterou_sugestao, "
                    + "data_registro, usuario_responsavel) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, h.getIdMovimento());
                stmt.setString(2, h.getDocumento());
                stmt.setString(3, h.getCliforCodigo());
                stmt.setString(4, h.getCliforNome());
                stmt.setDouble(5, h.getValorPago());
                stmt.setDate(6, java.sql.Date.valueOf(h.getDtVencimento()));
                stmt.setDate(7, java.sql.Date.valueOf(h.getDtPagamento()));
                stmt.setString(8, h.getContaPagadoraId());
                stmt.setString(9, h.getContaPagadoraNome());
                stmt.setString(10, h.getModoEfetivo() != null ? h.getModoEfetivo().getCodigo() : "OUTRO");
                stmt.setString(11, h.getContaComplementoId());
                stmt.setString(12, h.getContaComplementoNome());
                stmt.setDouble(13, h.getValorComplemento());
                stmt.setString(14, h.getModoComplemento() != null ? h.getModoComplemento().getCodigo() : null);
                stmt.setString(15, h.getEstrategiaUsada() != null ? h.getEstrategiaUsada().name() : "SEM_CONTA_PREFERENCIAL");
                stmt.setBoolean(16, h.isFoiSugestaoAutomatica());
                stmt.setBoolean(17, h.isUsuarioAlterouSugestao());
                stmt.setString(18, h.getUsuarioResponsavel());
                stmt.executeUpdate();
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) h.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Erro ao gravar histórico de pagamento no banco", e);
        }

        historicoDecisoes.add(h);

        // Atualizar mapas de frequência
        String chave = h.getChavePreferencia();
        preferenciasFornecedor.merge(chave, 1, Integer::sum);

        if (h.getValorComplemento() > 0) {
            String chaveComp = h.getChaveComplemento();
            if (!chaveComp.isEmpty()) {
                preferenciasComplemento.merge(chaveComp, 1, Integer::sum);
            }
        }

        // Atualizar modo mais usado da conta pagadora
        if (sugestao.getContaPagadoraId() != null && sugestao.getModoEfetivo() != null) {
            modoMaisUsadoPorConta.put(sugestao.getContaPagadoraId(), sugestao.getModoEfetivo());
        }

        LOG.info("decisão registrada: " + h);
    }

    /**
     * Força recarregamento do histórico (útil após importação de dados).
     */
    public void recarregarHistorico() {
        historicoCarregado = false;
        historicoDecisoes.clear();
        preferenciasFornecedor.clear();
        preferenciasComplemento.clear();
        modoMaisUsadoPorConta.clear();
        carregarHistoricoDecisoes();
    }

    /**
     * Busca o nome do fornecedor/cliente no tbclifor pelo código.
     * Usado porque a view_movimento pode retornar vCliFor incorreto.
     */
    private String buscarNomeFornecedor(Connection conn, String cliforCodigo) {
        if (cliforCodigo == null || cliforCodigo.trim().isEmpty()) return null;
        String sql = "SELECT nomeCliFor FROM tbclifor WHERE codCliFor = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, cliforCodigo.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("nomeCliFor");
                }
            }
        } catch (SQLException e) {
            System.err.println("[WARN] Erro ao buscar nome fornecedor " + cliforCodigo + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Retorna resumo das preferências aprendidas para debug/UI.
     */
    public String getResumoPreferencias() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== PREFERÊNCIAS APRENDIDAS ===\n");
        sb.append("Total decisões no histórico: ").append(historicoDecisoes.size()).append("\n");
        sb.append("preferências únicas (fornecedor|conta|modo): ").append(preferenciasFornecedor.size()).append("\n\n");

        // Top 10 preferências
        preferenciasFornecedor.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .forEach(e -> sb.append("  ").append(e.getKey()).append(" à ").append(e.getValue()).append(" vezes\n"));

        return sb.toString();
    }

    /**
     * Busca conta na lista pelo código.
     */
    private ContaSaldo buscarContaPorCodigo(List<ContaSaldo> contas, String codigo) {
        if (codigo == null || codigo.isEmpty()) return null;
        for (ContaSaldo c : contas) {
            if (codigo.equals(c.getCodigo())) return c;
        }
        return null;
    }
}