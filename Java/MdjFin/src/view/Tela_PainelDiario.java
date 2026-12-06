package view;

import controller.PainelDiarioController;
import model.EstrategiaExecucao;
import model.ModoPagamento;
import model.SugestaoLiquidacao;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Component;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Tela_PainelDiario extends JFrame {

    // ==================== ABA 1: RESUMO CLÁSSICO ====================
    private JLabel lblSaldoInicial, lblTotalEntradas, lblTotalSaidas, lblSaldoFinal;
    private JLabel lblSaldoPoupanca, lblSugestaoAplicar, lblSugestaoSegura;
    private JLabel lblAlerta, lblMenorSaldoFuturo, lblDataMenorSaldo;
    private JTextArea txtObservacoes;
    private JTable tabelaEntradas, tabelaSaidas;
    private JButton btnAtualizarClassico, btnFecharClassico;

    // ==================== ABA 2: SUGESTÕES INTELIGENTES ====================
    private JTable tabelaSugestoes;
    private DefaultTableModel modeloSugestoes;
    private JButton btnAtualizarSugestoes, btnAutorizarSelecao, btnFecharSugestoes;
    private JLabel lblResumoSugestoes;
    private JTextArea txtLogSugestoes;
    private JComboBox<String> comboEstrategia;
    private JLabel lblTotalSugerido;

    private final PainelDiarioController controller = new PainelDiarioController();
    private Window parentWindow;
    private BigDecimal valorReservaAtual = new BigDecimal("0.00");
    private List<SugestaoLiquidacao> sugestoesAtuais = List.of();

    public Tela_PainelDiario() {
        this(null);
    }

    public Tela_PainelDiario(Window parent) {
        this.parentWindow = parent;
        setTitle("Painel Diário Financeiro (MySQL)");
        setSize(1000, 750);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        initComponents();

        SwingUtilities.invokeLater(() -> {
            carregarAbaClassica();
            carregarAbaSugestoes();
        });
    }

    private void initComponents() {
        JPanel painelPrincipal = new JPanel(new BorderLayout(10, 10));
        painelPrincipal.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel painelTitulo = new JPanel(new BorderLayout());
        JLabel titulo = new JLabel("Painel Diário Financeiro");
        titulo.setFont(new Font("Arial", Font.BOLD, 20));
        painelTitulo.add(titulo, BorderLayout.WEST);
        
        comboEstrategia = new JComboBox<>(new String[]{"TODAS", "QUITAR_VENCIDOS_PRIMEIRO", "MENOR_VALOR_PRIMEIRO", "MAIOR_JUROS_PRIMEIRO", "FORNECEDOR_CRITICO_PRIMEIRO", "CONSERVAR_CAIXA", "SALDO_INSUFICIENTE_TOTAL"});
        comboEstrategia.setPreferredSize(new Dimension(250, 30));
        comboEstrategia.addActionListener(e -> filtrarSugestoesPorEstrategia());
        painelTitulo.add(comboEstrategia, BorderLayout.EAST);
        
        painelPrincipal.add(painelTitulo, BorderLayout.NORTH);

        JTabbedPane abas = new JTabbedPane();
        
        JPanel abaClassica = criarAbaResumoClassico();
        abas.addTab("Resumo Clássico", abaClassica);
        
        JPanel abaSugestoes = criarAbaSugestoesInteligentes();
        abas.addTab("Sugestões Inteligentes", abaSugestoes);
        
        painelPrincipal.add(abas, BorderLayout.CENTER);

        add(painelPrincipal);
    }

    private JPanel criarAbaResumoClassico() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));

        JPanel painelSaldos = new JPanel(new GridLayout(4, 3, 10, 10));
        painelSaldos.setBorder(BorderFactory.createTitledBorder("Saldos e Projeções"));

        lblSaldoInicial = criarLabelValor();
        lblTotalEntradas = criarLabelValor();
        lblTotalSaidas = criarLabelValor();
        lblSaldoFinal = criarLabelValor();
        lblSaldoPoupanca = criarLabelValor();
        lblSugestaoAplicar = criarLabelValor();
        lblSugestaoSegura = criarLabelValor();
        lblAlerta = criarLabelValor();
        lblMenorSaldoFuturo = criarLabelValor();
        lblDataMenorSaldo = criarLabelValor();

        painelSaldos.add(criarPainelComLabel("Saldo Inicial (Caixa/Bancos):", lblSaldoInicial));
        painelSaldos.add(criarPainelComLabel("Entradas do Dia:", lblTotalEntradas));
        painelSaldos.add(criarPainelComLabel("Saídas do Dia:", lblTotalSaidas));
        painelSaldos.add(criarPainelComLabel("Saldo Final Projetado:", lblSaldoFinal));
        painelSaldos.add(criarPainelComLabel("Reserva na Poupança:", lblSaldoPoupanca));
        painelSaldos.add(criarPainelComLabel("Sugestão Aplicação:", lblSugestaoAplicar));
        painelSaldos.add(criarPainelComLabel("Sugestão Segura (Futuro):", lblSugestaoSegura));
        painelSaldos.add(criarPainelComLabel("Alerta de Fluxo:", lblAlerta));
        painelSaldos.add(new JPanel());
        painelSaldos.add(criarPainelComLabel("Menor Saldo (90 dias):", lblMenorSaldoFuturo));
        painelSaldos.add(criarPainelComLabel("Data do Menor Saldo:", lblDataMenorSaldo));

        painel.add(painelSaldos, BorderLayout.NORTH);

        txtObservacoes = new JTextArea(6, 50);
        txtObservacoes.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txtObservacoes.setEditable(false);
        txtObservacoes.setLineWrap(true);
        txtObservacoes.setWrapStyleWord(true);
        JScrollPane scrollObservacoes = new JScrollPane(txtObservacoes);
        scrollObservacoes.setBorder(BorderFactory.createTitledBorder("Análise da LIA e Sugestões"));

        JPanel painelTabelas = new JPanel(new GridLayout(1, 2, 10, 10));

        tabelaEntradas = new JTable(new DefaultTableModel(new Object[]{"Descrição", "Valor"}, 0));
        tabelaSaidas = new JTable(new DefaultTableModel(new Object[]{"Descrição", "Valor"}, 0));

        painelTabelas.add(new JScrollPane(tabelaEntradas));
        painelTabelas.add(new JScrollPane(tabelaSaidas));

        JPanel painelConteudoMeio = new JPanel(new BorderLayout(5, 5));
        painelConteudoMeio.add(scrollObservacoes, BorderLayout.NORTH);
        painelConteudoMeio.add(painelTabelas, BorderLayout.CENTER);

        painel.add(painelConteudoMeio, BorderLayout.CENTER);

        JPanel painelBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnAtualizarClassico = new JButton("Atualizar Dados");
        btnAtualizarClassico.addActionListener(e -> carregarAbaClassica());
        btnFecharClassico = new JButton("Fechar");
        btnFecharClassico.addActionListener(e -> dispose());

        painelBotoes.add(btnAtualizarClassico);
        painelBotoes.add(btnFecharClassico);
        painel.add(painelBotoes, BorderLayout.SOUTH);

        return painel;
    }

    private JPanel criarAbaSugestoesInteligentes() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new BorderLayout(5, 5));
        JPanel toolbarLeft = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JPanel toolbarRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        btnAtualizarSugestoes = new JButton("Atualizar Sugestões");
        btnAtualizarSugestoes.addActionListener(e -> carregarAbaSugestoes());
        toolbarLeft.add(btnAtualizarSugestoes);

        btnAutorizarSelecao = new JButton("Autorizar Selecionados");
        btnAutorizarSelecao.addActionListener(e -> autorizarSelecionados());
        btnAutorizarSelecao.setEnabled(false);
        toolbarLeft.add(btnAutorizarSelecao);

        lblTotalSugerido = new JLabel("Total sugerido: R$ 0,00");
        lblTotalSugerido.setFont(new Font("Arial", Font.BOLD, 14));
        lblTotalSugerido.setForeground(new Color(0, 100, 200));
        toolbarRight.add(lblTotalSugerido);

        btnFecharSugestoes = new JButton("Fechar");
        btnFecharSugestoes.addActionListener(e -> dispose());
        toolbarRight.add(btnFecharSugestoes);

        toolbar.add(toolbarLeft, BorderLayout.WEST);
        toolbar.add(toolbarRight, BorderLayout.EAST);
        painel.add(toolbar, BorderLayout.NORTH);

        String[] colunas = {"\u2713", "Estratégia", "Tipo", "Descrição", "Vencimento", "Valor", "Conta", "Fornecedor/Cliente", "Justificativa"};
        modeloSugestoes = new DefaultTableModel(colunas, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : String.class;
            }
            
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 0;
            }
        };
        
        tabelaSugestoes = new JTable(modeloSugestoes);
        tabelaSugestoes.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        tabelaSugestoes.getColumnModel().getColumn(0).setMaxWidth(40);
        tabelaSugestoes.getColumnModel().getColumn(1).setPreferredWidth(150);
        tabelaSugestoes.getColumnModel().getColumn(2).setPreferredWidth(100);
        tabelaSugestoes.getColumnModel().getColumn(3).setPreferredWidth(200);
        tabelaSugestoes.getColumnModel().getColumn(4).setPreferredWidth(90);
        tabelaSugestoes.getColumnModel().getColumn(5).setPreferredWidth(100);
        tabelaSugestoes.getColumnModel().getColumn(6).setPreferredWidth(120);
        tabelaSugestoes.getColumnModel().getColumn(7).setPreferredWidth(150);
        tabelaSugestoes.getColumnModel().getColumn(8).setPreferredWidth(250);
        tabelaSugestoes.setRowHeight(24);
        tabelaSugestoes.setAutoCreateRowSorter(true);
        
        tabelaSugestoes.getModel().addTableModelListener(e -> {
            boolean algumSelecionado = false;
            for (int i = 0; i < modeloSugestoes.getRowCount(); i++) {
                if (Boolean.TRUE.equals(modeloSugestoes.getValueAt(i, 0))) {
                    algumSelecionado = true;
                    break;
                }
            }
            btnAutorizarSelecao.setEnabled(algumSelecionado);
            atualizarTotalSelecionado();
        });

        JScrollPane scrollTabela = new JScrollPane(tabelaSugestoes);
        scrollTabela.setBorder(BorderFactory.createTitledBorder("Sugestões de Liquidação para Hoje"));
        painel.add(scrollTabela, BorderLayout.CENTER);

        JPanel painelInferior = new JPanel(new BorderLayout(5, 5));
        
        lblResumoSugestoes = new JLabel("Nenhuma Sugestão carregada");
        lblResumoSugestoes.setFont(new Font("Arial", Font.PLAIN, 12));
        lblResumoSugestoes.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        painelInferior.add(lblResumoSugestoes, BorderLayout.NORTH);

        txtLogSugestoes = new JTextArea(4, 50);
        txtLogSugestoes.setFont(new Font("Monospaced", Font.PLAIN, 11));
        txtLogSugestoes.setEditable(false);
        txtLogSugestoes.setLineWrap(true);
        txtLogSugestoes.setWrapStyleWord(true);
        txtLogSugestoes.setBackground(new Color(245, 245, 245));
        JScrollPane scrollLog = new JScrollPane(txtLogSugestoes);
        scrollLog.setBorder(BorderFactory.createTitledBorder("Log de Decisões / Aprendizado"));
        scrollLog.setPreferredSize(new Dimension(0, 100));
        painelInferior.add(scrollLog, BorderLayout.CENTER);

        painel.add(painelInferior, BorderLayout.SOUTH);

        return painel;
    }

    private JLabel criarLabelValor() {
        JLabel label = new JLabel("R$ 0,00");
        label.setFont(new Font("Arial", Font.BOLD, 14));
        label.setForeground(new Color(0, 100, 200));
        return label;
    }

    private JPanel criarPainelComLabel(String rotulo, JLabel valor) {
        JPanel painel = new JPanel(new BorderLayout(2, 2));
        JLabel label = new JLabel(rotulo);
        label.setFont(new Font("Arial", Font.PLAIN, 11));
        painel.add(label, BorderLayout.NORTH);
        painel.add(valor, BorderLayout.CENTER);
        return painel;
    }

    public void carregarAbaClassica() {
        String input = JOptionPane.showInputDialog(this, "Reserva fixa para cálculo de Aplicação:", valorReservaAtual);
        if (input != null) {
            try {
                valorReservaAtual = new BigDecimal(input.replace(",", "."));
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Valor inválido. Usando reserva anterior: " + valorReservaAtual);
            }
        }

        new Thread(() -> {
            try {
                Date hoje = new Date();
                PainelDiarioController.RelatorioPainel rel = PainelDiarioController.gerarRelatorio(hoje, valorReservaAtual);
                SwingUtilities.invokeLater(() -> atualizarInterfaceClassica(rel));
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Erro ao processar dados: " + e.getMessage()));
            }
        }).start();
    }

    private void atualizarInterfaceClassica(PainelDiarioController.RelatorioPainel rel) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        Color corVerde = new Color(0, 120, 0);
        Color corVermelha = new Color(180, 0, 0);

        lblSaldoInicial.setText(nf.format(rel.saldoInicial));
        lblTotalEntradas.setText(nf.format(rel.totalEntradas()));
        lblTotalSaidas.setText(nf.format(rel.totalSaidas().negate()));
        lblSaldoFinal.setText(nf.format(rel.saldoFinalDia));
        lblSaldoFinal.setForeground(rel.saldoFinalDia.signum() < 0 ? corVermelha : corVerde);

        lblSaldoPoupanca.setText(nf.format(rel.saldoPoupanca));
        lblSugestaoAplicar.setText(nf.format(rel.sugestaoAplicar));
        lblSugestaoSegura.setText(nf.format(rel.sugestaoSeguraAplicar));
        lblSugestaoSegura.setForeground(rel.sugestaoSeguraAplicar.signum() <= 0 ? corVermelha : corVerde);

        lblMenorSaldoFuturo.setText(nf.format(rel.menorSaldoProjetado));
        lblDataMenorSaldo.setText(rel.dataMenorSaldo);

        lblAlerta.setText(rel.alerta.isEmpty() ? "Normal" : rel.alerta);
        lblAlerta.setForeground(rel.alerta.isEmpty() ? corVerde : corVermelha);

        DefaultTableModel mEntradas = (DefaultTableModel) tabelaEntradas.getModel();
        mEntradas.setRowCount(0);
        rel.entradas.forEach(m -> mEntradas.addRow(new Object[]{m.descricao, nf.format(m.valor)}));

        DefaultTableModel mSaidas = (DefaultTableModel) tabelaSaidas.getModel();
        mSaidas.setRowCount(0);
        rel.saidas.forEach(m -> mSaidas.addRow(new Object[]{m.descricao, nf.format(m.valor)}));

        StringBuilder sb = new StringBuilder();
        sb.append("ANÁLISE DE FLUXO:\n");
        sb.append("- Considerada reserva de segurança: ").append(nf.format(valorReservaAtual)).append("\n");
        if (rel.saldoFinalDia.signum() < 0) {
            sb.append("- ATENÇÃO: Saldo do dia negativo. Verifique resgate da Poupança.\n");
        }
        if (rel.menorSaldoProjetado.signum() < 0) {
            sb.append("- RISCO FUTURO: Projeção aponta saldo negativo em ").append(rel.dataMenorSaldo).append("\n");
        }
        txtObservacoes.setText(sb.toString());
    }

    private void carregarAbaSugestoes() {
        new Thread(() -> {
            try {
                List<SugestaoLiquidacao> sugestoes = PainelDiarioController.gerarSugestoesInteligentesHoje();
                sugestoesAtuais = sugestoes;
                SwingUtilities.invokeLater(() -> atualizarTabelaSugestoes(sugestoes));
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Erro ao carregar sugestões: " + e.getMessage());
                    txtLogSugestoes.setText("ERRO: " + e.getMessage());
                });
            }
        }).start();
    }

    private void atualizarTabelaSugestoes(List<SugestaoLiquidacao> sugestoes) {
        modeloSugestoes.setRowCount(0);
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        
        BigDecimal totalGeral = BigDecimal.ZERO;
        int countPorEstrategia = 0;
        EstrategiaExecucao estrategiaSelecionada = getEstrategiaSelecionada();
        
        for (SugestaoLiquidacao s : sugestoes) {
            if (estrategiaSelecionada != null && s.getEstrategia() != estrategiaSelecionada) {
                continue;
            }
            
            countPorEstrategia++;
            totalGeral = totalGeral.add(BigDecimal.valueOf(s.getValorTitulo()));
            
            String estrategiaStr = s.getEstrategia() != null ? s.getEstrategia().name() : "N/A";
            String tipoStr = s.getModoEfetivo() != null ? s.getModoEfetivo().name() : "N/A";
            String descricao = s.getDescricao() != null ? s.getDescricao() : "";
            String vencimento = s.getDtVencimento() != null ? s.getDtVencimento().format(dtf) : "";
            String valor = nf.format(BigDecimal.valueOf(s.getValorTitulo()));
            String conta = s.getContaPagadoraNome() != null ? s.getContaPagadoraNome() : "";
            String clifor = s.getCliforNome() != null ? s.getCliforNome() : "";
            String justificativa = s.getJustificativa() != null ? s.getJustificativa() : "";
            
            modeloSugestoes.addRow(new Object[]{
                false,
                estrategiaStr,
                tipoStr,
                descricao,
                vencimento,
                valor,
                conta,
                clifor,
                justificativa
            });
        }
        
        lblResumoSugestoes.setText(String.format("Exibindo %d de %d sugestões | Estratégia: %s", 
            countPorEstrategia, sugestoes.size(), 
            estrategiaSelecionada != null ? estrategiaSelecionada.name() : "TODAS"));
        lblTotalSugerido.setText("Total sugerido: " + nf.format(totalGeral));
        
        String resumoAprendizado = PainelDiarioController.getResumoPreferenciasAprendidas();
        txtLogSugestoes.setText("APRENDIZADO DO SISTEMA:\n" + resumoAprendizado);
    }

    private EstrategiaExecucao getEstrategiaSelecionada() {
        String selected = (String) comboEstrategia.getSelectedItem();
        if (selected == null || "TODAS".equals(selected)) return null;
        try {
            return EstrategiaExecucao.valueOf(selected);
        } catch (Exception e) {
            return null;
        }
    }

    private void filtrarSugestoesPorEstrategia() {
        atualizarTabelaSugestoes(sugestoesAtuais);
    }

    private void atualizarTotalSelecionado() {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < modeloSugestoes.getRowCount(); i++) {
            if (Boolean.TRUE.equals(modeloSugestoes.getValueAt(i, 0))) {
                String valorStr = (String) modeloSugestoes.getValueAt(i, 5);
                try {
                    String limpo = valorStr.replace("R$", "").replace(".", "").replace(",", ".").trim();
                    total = total.add(new BigDecimal(limpo));
                } catch (Exception ignored) {}
            }
        }
        lblTotalSugerido.setText("Selecionado: " + nf.format(total) + " | Total: " + nf.format(
            sugestoesAtuais.stream()
                .filter(s -> getEstrategiaSelecionada() == null || s.getEstrategia() == getEstrategiaSelecionada())
                .map(s -> BigDecimal.valueOf(s.getValorTitulo()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
        ));
    }

    private void autorizarSelecionados() {
        List<SugestaoLiquidacao> selecionadas = new java.util.ArrayList<>();
        for (int i = 0; i < modeloSugestoes.getRowCount(); i++) {
            if (Boolean.TRUE.equals(modeloSugestoes.getValueAt(i, 0))) {
                for (SugestaoLiquidacao s : sugestoesAtuais) {
                    if (s.getEstrategia() != null && s.getEstrategia().name().equals(modeloSugestoes.getValueAt(i, 1))
                            && s.getDescricao() != null && s.getDescricao().equals(modeloSugestoes.getValueAt(i, 3))) {
                        selecionadas.add(s);
                        break;
                    }
                }
            }
        }
        
        if (selecionadas.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nenhuma Sugestão selecionada.");
            return;
        }
        
        // Para cada seleção, mostrar dialog de confirmação com escolha de modo de pagamento
        new Thread(() -> {
            try {
                String usuario = System.getProperty("user.name", "usuario");
                int autorizados = 0;
                
                for (SugestaoLiquidacao s : selecionadas) {
                    if (s.getEstrategia() == EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL) {
                        int confirm = JOptionPane.showConfirmDialog(this,
                            "Esta Sugestão está marcada como SALDO INSUFICIENTE TOTAL.\nDeseja autorizar mesmo assim?",
                            "Confirmação", JOptionPane.YES_NO_OPTION);
                        if (confirm != JOptionPane.YES_OPTION) continue;
                    }
                    
                    // Dialog para escolher modo de pagamento
                    ModoPagamento modoSugerido = s.getModoEfetivo();
                    if (modoSugerido == null) modoSugerido = ModoPagamento.PIX;
                    ModoPagamento[] modos = ModoPagamento.values();
                    JComboBox<ModoPagamento> comboModo = new JComboBox<>(modos);
                    comboModo.setSelectedItem(modoSugerido);
                    comboModo.setRenderer(new DefaultListCellRenderer() {
                        @Override
                        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                            if (value instanceof ModoPagamento) {
                                ModoPagamento m = (ModoPagamento) value;
                                setText(m.getDescricao());
                            }
                            return this;
                        }
                    });
                    
                    JPanel panel = new JPanel(new GridLayout(0, 1));
                    panel.add(new JLabel("Modo de pagamento para: " + s.getDocumento() + " - " + s.getCliforNome()));
                    panel.add(comboModo);
                    
                    int result = JOptionPane.showConfirmDialog(this, panel,
                        "Confirmar autorização do pagamento?", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
                    
                    if (result != JOptionPane.OK_OPTION) continue;
                    
                    // Atualizar modo na sugestão antes de registrar
                    ModoPagamento modoEscolhido = (ModoPagamento) comboModo.getSelectedItem();
                    s.setModoEfetivo(modoEscolhido);
                    
                    // Registrar decisão no motor de aprendizado
                    PainelDiarioController.registrarDecisaoEfetivada(s, usuario);
                    autorizados++;
                }
                
                final int totalAutorizados = autorizados;
                SwingUtilities.invokeLater(() -> {
                    if (totalAutorizados > 0) {
                        JOptionPane.showMessageDialog(this,
                            totalAutorizados + " pagamento(s) autorizado(s) e registrado(s) no histórico.",
                            "Autorizado", JOptionPane.INFORMATION_MESSAGE);
                        txtLogSugestoes.setText("DECISÕES REGISTRADAS:\n" + PainelDiarioController.getResumoPreferenciasAprendidas());
                        carregarAbaSugestoes();
                    } else {
                        JOptionPane.showMessageDialog(this, "Nenhum pagamento foi autorizado.");
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> 
                    JOptionPane.showMessageDialog(this, "Erro ao registrar decisões: " + e.getMessage()));
            }
        }).start();
    }
}