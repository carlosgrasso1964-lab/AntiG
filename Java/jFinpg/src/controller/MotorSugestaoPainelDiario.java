package controller;

import model.ContaSaldo;
import model.EstrategiaExecucao;
import model.HistoricoDecisaoPagamento;
import model.ModoPagamento;
import model.SugestaoLiquidacao;
import utilitarios.Conexao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.math.BigDecimal;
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
 * Motor de inteligência do Painel Diário (versão PostgreSQL / jFinpg).
 * Analisa títulos a pagar do dia, saldos por conta, histórico de decisões
 * e gera sugestões de liquidação com estratégia, justificativa e score de confiança.
 *
 * Regras de decisão (conforme conversa com Gemini):
 * 1. PREFERENCIAL_COBRE: Conta preferencial tem saldo livre para pagar nela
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

    private final Conexao conexao;

    // Cache de histórico de decisões (carregado sob demanda)
    private List<HistoricoDecisaoPagamento> historicoDecisoes = new ArrayList<>();
    private boolean historicoCarregado = false;

    // Mapa de preferências aprendidas: chave = "clifor|conta|modo" -> contagem
    private final Map<String, Integer> preferenciasFornecedor = new HashMap<>();
    // Mapa de preferências de complemento: chave = "contaOrigem|contaDestino|modo" -> contagem
    private final Map<String, Integer> preferenciasComplemento = new HashMap<>();
    // Modo mais usado por conta
    private final Map<String, ModoPagamento> modoMaisUsadoPorConta = new HashMap<>();

    public MotorSugestaoPainelDiario() throws SQLException, ClassNotFoundException {
        this.conexao = new Conexao();
    }

    /**
     * Gera sugestões de liquidação para todos os títulos a pagar do dia informado.
     * Retorna lista ordenada por: prioridade da estratégia, vencimento, valor (maior primeiro).
     */
    public List<SugestaoLiquidacao> gerarSugestoesDoDia(LocalDate dataReferencia) {
        List<SugestaoLiquidacao> sugestoes = new ArrayList<>();

        System.out.println("[DEBUG] gerarSugestoesDoDia: dataReferencia=" + dataReferencia);

        try {
            // 1. Buscar títulos a pagar do dia PRIMEIRO (rápido, mostra resultado imediato)
            List<SugestaoLiquidacao> titulosDoDia = buscarTitulosAPagarDoDia(dataReferencia);

            System.out.println("[DEBUG] gerarSugestoesDoDia: titulosDoDia size=" + titulosDoDia.size());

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
                                .thenComparing(SugestaoLiquidacao::getValorTitulo, Comparator.nullsLast(Comparator.reverseOrder())));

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
            String[] partes = entry.getKey().split("\\|");
            if (partes.length >= 2 && partes[0].equals(clifor) && entry.getValue() > melhorContagem) {
                melhorContagem = entry.getValue();
                melhorChave = entry.getKey();
            }
        }

        if (melhorChave != null) {
            String[] partesChave = melhorChave.split("\\|");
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

        // Fallback: conta dos grupos prioritários ("Contas à Pagar", "Bancos", "Caixas") 
        // com MENOR saldo suficiente (saldo ASC) para preservar saldos maiores,
        // respeitando a ordem natural da query (g.cod_Geral, r.nomebco) como desempate à igual ao jFinNslt
        List<ContaSaldo> contasComSaldo = contas.stream()
                .filter(c -> c.podeCobrir(titulo.getValorTitulo()))
                .filter(c -> "Contas à Pagar".equals(c.getNomeGrupo()) || "Bancos".equals(c.getNomeGrupo()) || "Caixas".equals(c.getNomeGrupo()))
                .sorted(Comparator.comparing(ContaSaldo::getSaldoLivreProjetado))
                .toList();

        // DEBUG: ver grupos e saldos
        System.out.println("[DEBUG] Contas disponíveis para fallback:");
        for (ContaSaldo c : contas) {
            if (c.podeCobrir(titulo.getValorTitulo())) {
                System.out.println("  " + c.getNomeExibicao() + " | grupo=" + c.getNomeGrupo() + " | saldo=" + c.getSaldoLivreProjetado());
            }
        }
        System.out.println("[DEBUG] Contas filtradas (Bancos/Contas à Pagar/Caixas): " + contasComSaldo.size());

        if (!contasComSaldo.isEmpty()) {
            ContaSaldo c = contasComSaldo.get(0);
            System.out.println("[DEBUG] Conta selecionada: " + c.getNomeExibicao() + " | grupo=" + c.getNomeGrupo() + " | saldo=" + c.getSaldoLivreProjetado());
            titulo.setContaPreferencialId(c.getCodigo());
            titulo.setContaPreferencialNome(c.getNomeExibicao());
            titulo.setSaldoContaPreferencial(c.getSaldoLivreProjetado());
            titulo.setModoPreferencial(c.getModoMaisUsado());
            return;
        }

        // Sem saldo na preferência - primeira conta com saldo
        for (ContaSaldo c : contas) {
            if (c.podeCobrir(titulo.getValorTitulo())) {
                titulo.setContaPreferencialId(c.getCodigo());
                titulo.setContaPreferencialNome(c.getNomeExibicao());
                titulo.setSaldoContaPreferencial(c.getSaldoLivreProjetado());
                titulo.setModoPreferencial(c.getModoMaisUsado());
                return;
            }
        }

        // Sem conta com saldo - marcar como indefinida
        titulo.setContaPreferencialId("");
        titulo.setContaPreferencialNome("NENHUMA COM SALDO");
        titulo.setSaldoContaPreferencial(BigDecimal.ZERO);
        titulo.setModoPreferencial(ModoPagamento.PIX);
    }

    /**
     * Busca o nome real do fornecedor no tbclifor usando o código clifor.
     * O vclifor da view pode vir como classificação, não o nome real.
     */
    private String buscarNomeFornecedor(Connection con, String cliforCodigo) {
        if (cliforCodigo == null || cliforCodigo.isBlank()) {
            return "";
        }
        String sql = "SELECT nomeclifor FROM tbclifor WHERE codclifor = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cliforCodigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String nome = rs.getString("nomeclifor");
                    return nome != null ? nome : "";
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Erro ao buscar nome do fornecedor: " + cliforCodigo, e);
        }
        return "";
    }

    /**
     * Seleciona a melhor conta pagadora aplicando as 6 regras de decisão.
     */
    private ContaSaldo selecionarContaPagadora(SugestaoLiquidacao titulo, List<ContaSaldo> contas) {
        String prefId = titulo.getContaPreferencialId();
        BigDecimal valor = titulo.getValorTitulo();

        ContaSaldo contaPref = buscarContaPorCodigo(contas, prefId);

        // REGRA 1: PREFERENCIAL_COBRE - preferencial tem saldo livre suficiente
        if (contaPref != null && contaPref.podeCobrir(valor)) {
            titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_COBRE);
            titulo.setJustificativa("Conta preferencial (" + contaPref.getNomeExibicao() + ") tem saldo livre suficiente (" +
                    contaPref.getSaldoLivreProjetado() + ") para cobrir o título");
            return contaPref;
        }

        // REGRA 2: OUTRA_CONTA_COBRE - preferencial sem saldo, outra cobre integral
        ContaSaldo outraComSaldo = buscarOutraContaComSaldo(contas, prefId, valor);
        if (outraComSaldo != null) {
            titulo.setEstrategia(EstrategiaExecucao.OUTRA_CONTA_COBRE);
            String prefNome = contaPref != null ? contaPref.getNomeExibicao() : "nenhuma";
            titulo.setJustificativa("Conta preferencial (" + prefNome + ") sem saldo; " +
                    outraComSaldo.getNomeExibicao() + " cobre integralmente (" + outraComSaldo.getSaldoLivreProjetado() + ")");
            return outraComSaldo;
        }

        // REGRA 3: PREFERENCIAL_PARCIAL_COMPLEMENTO - preferencial parcial + complemento de outra
        if (contaPref != null && contaPref.podeCobrirParcial(valor)) {
            BigDecimal valorPref = contaPref.valorDisponivelPara(valor);
            BigDecimal diferenca = valor.subtract(valorPref);
            ContaSaldo contaComplemento = buscarOutraContaComSaldo(contas, prefId, diferenca);
            if (contaComplemento != null) {
                titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_PARCIAL_COMPLEMENTO);
                titulo.setJustificativa("Preferencial (" + contaPref.getNomeExibicao() + ") cobre " + valorPref +
                        "; transfere " + diferenca + " de " + contaComplemento.getNomeExibicao() + " e paga na preferencial");
                return contaPref; // pagadora final é a preferencial
            }
        }

        // REGRA 4: PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL - preferencial parcial, outra paga integral (evita transferência)
        if (contaPref != null && contaPref.podeCobrirParcial(valor) && outraComSaldo != null) {
            // Se preferencial tem algo mas outra cobre tudo, melhor pagar na outra para evitar transferência
            titulo.setEstrategia(EstrategiaExecucao.PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL);
            titulo.setJustificativa("Preferencial (" + contaPref.getNomeExibicao() + ") tem saldo parcial; " +
                    outraComSaldo.getNomeExibicao() + " paga integral (" + outraComSaldo.getSaldoLivreProjetado() + ") à evita transferência");
            return outraComSaldo;
        }

        // REGRA 5: SALDO_INSUFICIENTE_TOTAL - nenhuma conta cobre
        boolean algumaTemSaldo = contas.stream().anyMatch(c -> c.podeCobrirParcial(valor));
        if (!algumaTemSaldo) {
            titulo.setEstrategia(EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL);
            titulo.setJustificativa("ALERTA: Nenhuma conta tem saldo livre projetado suficiente para cobrir o título de " + valor);
            // Retornar a conta com maior saldo livre (mesmo que insuficiente)
            ContaSaldo melhor = contas.stream()
                    .max(Comparator.comparing(ContaSaldo::getSaldoLivreProjetado))
                    .orElse(null);
            return melhor;
        }

        // REGRA 6: SEM_CONTA_PREFERENCIAL - sem preferência, maior saldo livre
        ContaSaldo maiorSaldo = contas.stream()
                .max(Comparator.comparing(ContaSaldo::getSaldoLivreProjetado))
                .orElse(null);

        titulo.setEstrategia(EstrategiaExecucao.SEM_CONTA_PREFERENCIAL);
        if (maiorSaldo != null) {
            titulo.setJustificativa("Sem preferência definida; " + maiorSaldo.getNomeExibicao() +
                    " tem maior saldo livre (" + maiorSaldo.getSaldoLivreProjetado() + ")");
        } else {
            titulo.setJustificativa("Sem preferência definida e sem contas com saldo disponível");
        }
        return maiorSaldo;
    }

    /** Busca outra conta (diferente da excluída) que possa cobrir o valor.
     *  Retorna a conta com MENOR saldo suficiente (saldo ASC) para preservar saldos maiores. */
    private ContaSaldo buscarOutraContaComSaldo(List<ContaSaldo> contas, String excluirId, BigDecimal valor) {
        return contas.stream()
                .filter(c -> !c.getCodigo().equals(excluirId))
                .filter(c -> c.podeCobrir(valor))
                .min(Comparator.comparing(ContaSaldo::getSaldoLivreProjetado))
                .orElse(null);
    }

    /** Monta a sugestão completa com conta pagadora, modo, complemento se necessário */
    private void montarSugestaoCompleta(SugestaoLiquidacao titulo, ContaSaldo contaPagadora, List<ContaSaldo> contas) {
        if (contaPagadora == null) {
            titulo.setContaPagadoraId("");
            titulo.setContaPagadoraNome("NENHUMA");
            titulo.setModoPagamento(ModoPagamento.PIX);
            titulo.setValorPagoNaConta(BigDecimal.ZERO);
            return;
        }

        BigDecimal valorTitulo = titulo.getValorTitulo();
        String prefId = titulo.getContaPreferencialId();
        ContaSaldo contaPref = buscarContaPorCodigo(contas, prefId);

        EstrategiaExecucao estrategia = titulo.getEstrategia();

        switch (estrategia) {
            case PREFERENCIAL_COBRE -> {
                // Paga tudo na preferencial
                titulo.setContaPagadoraId(contaPref.getCodigo());
                titulo.setContaPagadoraNome(contaPref.getNomeExibicao());
                titulo.setModoPagamento(titulo.getModoPreferencial());
                titulo.setValorPagoNaConta(valorTitulo);
            }

            case OUTRA_CONTA_COBRE -> {
                // Paga tudo na outra conta
                titulo.setContaPagadoraId(contaPagadora.getCodigo());
                titulo.setContaPagadoraNome(contaPagadora.getNomeExibicao());
                titulo.setModoPagamento(contaPagadora.getModoMaisUsado());
                titulo.setValorPagoNaConta(valorTitulo);
            }

            case PREFERENCIAL_PARCIAL_COMPLEMENTO -> {
                // Paga parcial na preferencial, transfere complemento de outra
                BigDecimal valorPref = contaPref.valorDisponivelPara(valorTitulo);
                BigDecimal diferenca = valorTitulo.subtract(valorPref);
                ContaSaldo contaComplemento = buscarOutraContaComSaldo(contas, prefId, diferenca);

                titulo.setContaPagadoraId(contaPref.getCodigo());
                titulo.setContaPagadoraNome(contaPref.getNomeExibicao());
                titulo.setModoPagamento(titulo.getModoPreferencial());
                titulo.setValorPagoNaConta(valorPref);

                if (contaComplemento != null) {
                    titulo.setContaComplementoId(contaComplemento.getCodigo());
                    titulo.setContaComplementoNome(contaComplemento.getNomeExibicao());
                    titulo.setModoComplemento(contaComplemento.getModoMaisUsado());
                    titulo.setValorComplemento(diferenca);
                }
            }

            case PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL -> {
                // Outra conta paga integral
                titulo.setContaPagadoraId(contaPagadora.getCodigo());
                titulo.setContaPagadoraNome(contaPagadora.getNomeExibicao());
                titulo.setModoPagamento(contaPagadora.getModoMaisUsado());
                titulo.setValorPagoNaConta(valorTitulo);
            }

            case SALDO_INSUFICIENTE_TOTAL -> {
                // Melhor esforço: conta com maior saldo
                titulo.setContaPagadoraId(contaPagadora.getCodigo());
                titulo.setContaPagadoraNome(contaPagadora.getNomeExibicao());
                titulo.setModoPagamento(contaPagadora.getModoMaisUsado());
                titulo.setValorPagoNaConta(contaPagadora.getSaldoLivreProjetado().min(valorTitulo));
            }

            case SEM_CONTA_PREFERENCIAL -> {
                // Maior saldo livre
                titulo.setContaPagadoraId(contaPagadora.getCodigo());
                titulo.setContaPagadoraNome(contaPagadora.getNomeExibicao());
                titulo.setModoPagamento(contaPagadora.getModoMaisUsado());
                titulo.setValorPagoNaConta(valorTitulo.min(contaPagadora.getSaldoLivreProjetado()));
            }
        }
    }

    /** Calcula score de confiança baseado em frequência histórica */
    private void calcularScoreConfianca(SugestaoLiquidacao titulo) {
        String clifor = titulo.getCliforCodigo();
        String contaPagadora = titulo.getContaPagadoraId();
        String modo = titulo.getModoPagamento() != null ? titulo.getModoPagamento().getCodigo() : "";

        if (clifor.isBlank() || contaPagadora.isBlank()) {
            titulo.setScoreConfianca(0.1); // Base mínima
            return;
        }

        String chave = clifor + "|" + contaPagadora + "|" + modo;
        int count = preferenciasFornecedor.getOrDefault(chave, 0);

        // Score baseado em frequência: 0.1 base + até 0.9 por histórico (logaritmo suave)
        double score = 0.1 + Math.min(0.9, count * 0.15);
        
        // Bônus se a estratégia é PREFERENCIAL_COBRE (mais confiável)
        if (titulo.getEstrategia() == EstrategiaExecucao.PREFERENCIAL_COBRE) {
            score = Math.min(1.0, score + 0.1);
        }
        // Penalidade se alerta
        if (titulo.isAlerta()) {
            score = Math.max(0.05, score - 0.3);
        }

        titulo.setScoreConfianca(score);
    }

    /** Carrega histórico de decisões do banco (tabela a ser criada: tbhistorico_pagamento) */
    private void carregarHistoricoDecisoes() {
        if (historicoCarregado) return;

        String sql = """
            SELECT h.clifor, h.conta_destino, h.modo, h.conta_origem, h.modo_complemento,
                   h.dt_vencimento, h.estrategia, h.score_confianca,
                   c.nomeclifor as clifor_nome, r.nomebco as conta_nome,
                   ro.nomebco as conta_origem_nome
            FROM tbhistorico_pagamento h
            LEFT JOIN tbclifor c ON c.codclifor = h.clifor
            LEFT JOIN tbrecursos r ON r.codigo = h.conta_destino
            LEFT JOIN tbrecursos ro ON ro.codigo = h.conta_origem
            WHERE h.dt_decisao >= CURRENT_DATE - INTERVAL '2 years'
            ORDER BY h.dt_decisao DESC
            """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String clifor = rs.getString("clifor");
                String cliforNome = rs.getString("clifor_nome");
                String contaDestino = rs.getString("conta_destino");
                String contaDestinoNome = rs.getString("conta_nome");
                String modoStr = rs.getString("modo");
                String contaOrigem = rs.getString("conta_origem");
                String contaOrigemNome = rs.getString("conta_origem_nome");
                String modoCompStr = rs.getString("modo_complemento");
                LocalDate dtVenc = rs.getDate("dt_vencimento") != null ? rs.getDate("dt_vencimento").toLocalDate() : LocalDate.now();
                String estratStr = rs.getString("estrategia");
                double score = rs.getDouble("score_confianca");

                HistoricoDecisaoPagamento h = new HistoricoDecisaoPagamento(
                    clifor, cliforNome != null ? cliforNome : "",
                    contaDestino, contaDestinoNome != null ? contaDestinoNome : "",
                    ModoPagamento.fromCodigo(modoStr),
                    contaOrigem, contaOrigemNome != null ? contaOrigemNome : "",
                    ModoPagamento.fromCodigo(modoCompStr),
                    dtVenc,
                    EstrategiaExecucao.valueOf(estratStr),
                    score
                );

                historicoDecisoes.add(h);

                // Atualizar mapas de preferência
                String chaveForn = h.getChavePreferenciaFornecedor();
                if (!chaveForn.isBlank()) {
                    preferenciasFornecedor.merge(chaveForn, 1, Integer::sum);
                }

                String chaveComp = h.getChavePreferenciaComplemento();
                if (!chaveComp.isBlank()) {
                    preferenciasComplemento.merge(chaveComp, 1, Integer::sum);
                }

                // Modo mais usado por conta
                if (modoStr != null && !modoStr.isBlank()) {
                    ModoPagamento modo = ModoPagamento.fromCodigo(modoStr);
                    modoMaisUsadoPorConta.merge(contaDestino, modo, (a, b) -> a); // mantÃ©m o primeiro (mais recente)
                }
            }

            historicoCarregado = true;
            System.out.println("[DEBUG] histórico carregado: " + historicoDecisoes.size() + " decisões");

        } catch (SQLException e) {
            // Tabela pode não existir ainda - não é erro fatal
            LOG.log(Level.INFO, "Tabela de histórico não encontrada ou erro ao carregar: " + e.getMessage());
            historicoCarregado = true;
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Erro ao processar histórico", e);
            historicoCarregado = true;
        }
    }

    /** Busca títulos a pagar do dia na view_movimento (PostgreSQL) */
    private List<SugestaoLiquidacao> buscarTitulosAPagarDoDia(LocalDate data) {
        List<SugestaoLiquidacao> lista = new ArrayList<>();

        String sql = """
                        SELECT vm.idMov, vm.documento, vm.Descr, vm.Valor, vm.dtvcto,
                               m.clifor, m.vclifor, vm.recurso, vm.vrecurso
                        FROM view_movimento vm
                        INNER JOIN tbmovimento m ON m.idmov = vm.idMov
                        WHERE vm.dtvcto <= ?
                          AND (
                              (vm.nome_c = 'Contas à Pagar' AND vm.dtapr IS NULL)
                              OR
                              (vm.recurso = '0079' OR vm.vrecurso = '2.001.003')
                          )
                          AND vm.statusmov NOT IN ('PG', 'TD', 'SI')
                        ORDER BY vm.dtvcto ASC, vm.Valor DESC
                        """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setDate(1, java.sql.Date.valueOf(data));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String cliforCod = rs.getString("clifor");
                    String vclifor = rs.getString("vclifor");
                    // Buscar nome real do fornecedor no tbclifor (vclifor da view pode ser classificação)
                    String nomeFornecedor = buscarNomeFornecedor(con, cliforCod);
                    if (nomeFornecedor.isBlank()) {
                        nomeFornecedor = vclifor; // fallback para o que veio da view
                    }

                    SugestaoLiquidacao s = new SugestaoLiquidacao(
                        rs.getInt("idMov"),
                        rs.getString("documento"),
                        rs.getString("Descr"),
                        rs.getBigDecimal("Valor"),
                        rs.getDate("dtvcto").toLocalDate(),
                        cliforCod,
                        nomeFornecedor,
                        rs.getString("recurso"),
                        rs.getString("vrecurso")
                    );
                    lista.add(s);
                }
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao buscar títulos a pagar do dia", e);
        }

        return lista;
    }

    /** Carrega saldos consolidados por conta (recurso) */
    private List<ContaSaldo> carregarSaldosContas(LocalDate dataReferencia) {
        List<ContaSaldo> contas = new ArrayList<>();
        Map<String, ContaSaldo> mapa = new HashMap<>();

        // 1. Buscar recursos ativos com seus saldos atuais (vsaldos)
        String sqlRecursos = """
                SELECT r.codigo, r.nomebco, r.agencia, r.fluxo, r.limite,
                       g.nome_c as grupo_nome,
                       COALESCE(v.saldos, 0) as saldo_atual
                FROM tbrecursos r
                LEFT JOIN gpprincipal g ON r.fk_gpprinc = g.cod_Geral
                LEFT JOIN vsaldos v ON v.recurso = r.codigo
                WHERE r.status = 'A'
                ORDER BY g.cod_Geral, r.nomebco
                """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sqlRecursos);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String codigo = rs.getString("codigo");
                String nomebco = rs.getString("nomebco");
                String agencia = rs.getString("agencia");
                String fluxo = rs.getString("fluxo");
                BigDecimal limite = rs.getBigDecimal("limite");
                String grupo = rs.getString("grupo_nome");
                BigDecimal saldo = rs.getBigDecimal("saldo_atual");

                String nomeExibicao = (nomebco != null ? nomebco : "") +
                    (agencia != null && !agencia.isBlank() ? " " + agencia : "");
                
                // Modo mais usado do histórico
                ModoPagamento modoMaisUsado = modoMaisUsadoPorConta.getOrDefault(codigo, ModoPagamento.PIX);

                ContaSaldo cs = new ContaSaldo(codigo, nomeExibicao, grupo, fluxo, limite, modoMaisUsado);
                cs.setSaldoAtual(saldo != null ? saldo : BigDecimal.ZERO);
                mapa.put(codigo, cs);
                contas.add(cs);
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao carregar recursos/saldos", e);
        }

        // 2. Débitos futuros (títulos a pagar não pagos) - próximos 120 dias
        String sqlDebitos = """
            SELECT vrecurso, SUM(Valor) as total
            FROM view_movimento
            WHERE dtVcto >= ? AND dtVcto <= ?
              AND (nome_c = 'Contas à Pagar' AND dtapr IS NULL)
              AND statusmov NOT IN ('PG', 'TD', 'SI')
            GROUP BY vrecurso
            """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sqlDebitos)) {

            stmt.setDate(1, java.sql.Date.valueOf(dataReferencia));
            stmt.setDate(2, java.sql.Date.valueOf(dataReferencia.plusDays(120)));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String recurso = rs.getString("vrecurso");
                    BigDecimal total = rs.getBigDecimal("total");
                    ContaSaldo cs = mapa.get(recurso);
                    if (cs != null) {
                        cs.setDebitosFuturos(total != null ? total : BigDecimal.ZERO);
                    }
                }
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao carregar Débitos futuros", e);
        }

        // 3. Créditos futuros (títulos a receber não recebidos) - próximos 120 dias
        String sqlCreditos = """
            SELECT vrecurso, SUM(Valor) as total
            FROM view_movimento
            WHERE dtVcto >= ? AND dtVcto <= ?
              AND (nome_c = 'Contas a Receber' AND dtapr IS NULL)
            GROUP BY vrecurso
            """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sqlCreditos)) {

            stmt.setDate(1, java.sql.Date.valueOf(dataReferencia));
            stmt.setDate(2, java.sql.Date.valueOf(dataReferencia.plusDays(120)));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String recurso = rs.getString("vrecurso");
                    BigDecimal total = rs.getBigDecimal("total");
                    ContaSaldo cs = mapa.get(recurso);
                    if (cs != null) {
                        cs.setCreditosFuturos(total != null ? total : BigDecimal.ZERO);
                    }
                }
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao carregar Créditos futuros", e);
        }

        // 4. Ajustes de contas já pagas/recebidas hoje (movimentos com dtApr = data)
        String sqlAjustes = """
            SELECT vrecurso, SUM(CASE WHEN Prev = 'V' THEN Valor ELSE -Valor END) as ajuste
            FROM view_movimento
            WHERE dtApr = ? AND statusMov != 'AB'
            GROUP BY vrecurso
            """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sqlAjustes)) {

            stmt.setDate(1, java.sql.Date.valueOf(dataReferencia));

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String recurso = rs.getString("vrecurso");
                    BigDecimal ajuste = rs.getBigDecimal("ajuste");
                    ContaSaldo cs = mapa.get(recurso);
                    if (cs != null && ajuste != null) {
                        // Ajustar saldo atual para refletir o que já entrou/saiu hoje
                        cs.setSaldoAtual(cs.getSaldoAtual().add(ajuste));
                    }
                }
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao carregar ajustes do dia", e);
        }

        return contas;
    }

    /** Busca conta por código no mapa */
    private ContaSaldo buscarContaPorCodigo(List<ContaSaldo> contas, String codigo) {
        if (codigo == null || codigo.isBlank()) return null;
        for (ContaSaldo c : contas) {
            if (c.getCodigo().equals(codigo)) return c;
        }
        return null;
    }

    /** Registra uma decisão do usuário para aprendizado futuro */
    public void registrarDecisao(HistoricoDecisaoPagamento decisao) {
        if (decisao == null) return;

        String sql = """
            INSERT INTO tbhistorico_pagamento
                (clifor, conta_destino, modo, conta_origem, modo_complemento,
                 dt_vencimento, dt_decisao, estrategia, score_confianca)
            VALUES (?, ?, ?, ?, ?, ?, NOW(), ?, ?)
            """;

        try (Connection con = conexao.faz_conexao();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setString(1, decisao.getCliforCodigo());
            stmt.setString(2, decisao.getContaCodigo());
            stmt.setString(3, decisao.getModo() != null ? decisao.getModo().getCodigo() : "PIX");
            stmt.setString(4, decisao.getContaOrigemCodigo());
            stmt.setString(5, decisao.getModoComplemento() != null ? decisao.getModoComplemento().getCodigo() : null);
            stmt.setDate(6, java.sql.Date.valueOf(decisao.getDataVencimento()));
            stmt.setString(7, decisao.getEstrategia().name());
            stmt.setDouble(8, decisao.getScoreConfianca());

            stmt.executeUpdate();

            // Atualizar caches em memÃ³ria
            historicoDecisoes.add(0, decisao);
            String chaveF = decisao.getChavePreferenciaFornecedor();
            if (!chaveF.isBlank()) preferenciasFornecedor.merge(chaveF, 1, Integer::sum);
            String chaveC = decisao.getChavePreferenciaComplemento();
            if (!chaveC.isBlank()) preferenciasComplemento.merge(chaveC, 1, Integer::sum);
            if (decisao.getModo() != null) {
                modoMaisUsadoPorConta.put(decisao.getContaCodigo(), decisao.getModo());
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Erro ao registrar decisão de pagamento", e);
        }
    }

    /** Retorna o histórico de decisões carregado */
    public List<HistoricoDecisaoPagamento> getHistoricoDecisoes() {
        return historicoDecisoes;
    }

    /** Força recarregamento do histórico na próxima chamada */
    public void invalidarCacheHistorico() {
        historicoCarregado = false;
        historicoDecisoes.clear();
        preferenciasFornecedor.clear();
        preferenciasComplemento.clear();
        modoMaisUsadoPorConta.clear();
    }
}