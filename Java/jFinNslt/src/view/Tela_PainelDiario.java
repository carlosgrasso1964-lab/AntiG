package view;

import controller.PainelDiarioController;
import model.EstrategiaExecucao;
import model.ModoPagamento;
import model.SugestaoLiquidacao;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Tela_PainelDiario extends JFrame {

    private JLabel lblSaldoInicial;
    private JLabel lblTotalEntradas;
    private JLabel lblTotalSaidas;
    private JLabel lblSaldoFinal;
    private JLabel lblSaldoPoupanca;
    private JLabel lblSugestaoAplicar;
    private JLabel lblSugestaoSegura;
    private JLabel lblAlerta;
    private JLabel lblMenorSaldoFuturo;
    private JLabel lblDataMenorSaldo;
    private JTextArea txtObservacoes;
    private JTable tabelaEntradas;
    private JTable tabelaSaidas;
    private JButton btnAtualizar;
    private JButton btnFechar;
    private Tela_Principal telaPrincipal;
    private BigDecimal valorReservaAtual = new BigDecimal("0.00");
    
    // Novos componentes para abas inteligentes
    private JTabbedPane abasPrincipais;
    private JTable tabelaSugestoes;
    private DefaultTableModel modeloSugestoes;
    private JLabel lblResumoSugestoes;
    private PainelDiarioController controller;
    private List<SugestaoLiquidacao> sugestoesAtuais;

    public Tela_PainelDiario() {
        this(null);
    }

    public Tela_PainelDiario(Tela_Principal principal) {
            this.telaPrincipal = principal;
            this.controller = new PainelDiarioController();

            setTitle("Painel Diário Financeiro");
            setSize(1200, 800);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            initComponents();

            SwingUtilities.invokeLater(() -> carregarDados());
        }

    private void initComponents() {
            JPanel painelPrincipal = new JPanel(new BorderLayout(10, 10));
            painelPrincipal.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

            JPanel painelTitulo = new JPanel(new BorderLayout());
            JLabel titulo = new JLabel("Painel Diário Financeiro");
            titulo.setFont(new Font("Arial", Font.BOLD, 20));
            painelTitulo.add(titulo, BorderLayout.WEST);
        
            // Botéo para recarregar histórico
            JButton btnRecarregarHistorico = new JButton("Recarregar Histórico");
            btnRecarregarHistorico.setToolTipText("Força recarregamento do histórico de decisões para aprendizado");
            btnRecarregarHistorico.addActionListener(e -> {
                controller.recarregarHistoricoMotor();
                JOptionPane.showMessageDialog(this, "Histórico recarregado com sucesso!");
                carregarDados();
            });
            painelTitulo.add(btnRecarregarHistorico, BorderLayout.EAST);
        
            painelPrincipal.add(painelTitulo, BorderLayout.NORTH);

            // JTabbedPane com duas abas
            abasPrincipais = new JTabbedPane();
        
            // ===== ABA 1: RESUMO CLÁSSICO (layout original) =====
            JPanel abaClassico = criarAbaClassico();
            abasPrincipais.addTab("\u2728 Resumo Clássico", abaClassico);
        
            // ===== ABA 2: SUGESTÕES INTELIGENTES (nova) =====
            JPanel abaInteligente = criarAbaInteligente();
            abasPrincipais.addTab("\uD83D\uDCA1 Sugestões Inteligentes", abaInteligente);
        
            painelPrincipal.add(abasPrincipais, BorderLayout.CENTER);

            // Painel de botões inferior
            JPanel painelBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));

            btnAtualizar = new JButton("Atualizar");
            btnAtualizar.addActionListener(e -> carregarDados());

            btnFechar = new JButton("Fechar");
            btnFechar.addActionListener(e -> jButtonFecharActionPerformed(e));

            painelBotoes.add(btnAtualizar);
            painelBotoes.add(btnFechar);
            painelPrincipal.add(painelBotoes, BorderLayout.SOUTH);

            add(painelPrincipal);
        }

    private JLabel criarLabelValor(String texto) {
        JLabel label = new JLabel("R$ 0,00");
        label.setFont(new Font("Arial", Font.BOLD, 14));
        return label;
    }

    private JPanel criarPainelComLabel(String rotulo, JLabel valor) {
        JPanel painel = new JPanel(new BorderLayout(5, 5));
        JLabel label = new JLabel(rotulo);
        label.setFont(new Font("Arial", Font.PLAIN, 12));
        painel.add(label, BorderLayout.NORTH);
        valor.setForeground(new Color(0, 100, 200));
        painel.add(valor, BorderLayout.CENTER);
        return painel;
    }

    // ===== MÉTODOS PARA CRIAR AS ABAS =====
    
    private JPanel criarAbaClassico() {
        JPanel painelCentro = new JPanel(new BorderLayout(10, 10));

        JPanel painelSaldos = new JPanel(new GridLayout(4, 3, 10, 10));
        painelSaldos.setBorder(BorderFactory.createTitledBorder("Saldos e Totais"));

        lblSaldoInicial = criarLabelValor("Saldo Inicial:");
        lblTotalEntradas = criarLabelValor("Total Entradas:");
        lblTotalSaidas = criarLabelValor("Total Saídas:");
        lblSaldoFinal = criarLabelValor("Saldo Final:");
        lblSaldoPoupanca = criarLabelValor("Poupança:");
        lblSugestaoAplicar = criarLabelValor("Sugestão:");
        lblSugestaoSegura = criarLabelValor("Segura:");
        lblAlerta = criarLabelValor("Alerta:");
        lblMenorSaldoFuturo = criarLabelValor("Menor Saldo:");
        lblDataMenorSaldo = criarLabelValor("Data:");

        painelSaldos.add(criarPainelComLabel("Saldo Inicial:", lblSaldoInicial));
        painelSaldos.add(criarPainelComLabel("Entradas:", lblTotalEntradas));
        painelSaldos.add(criarPainelComLabel("Saídas:", lblTotalSaidas));
        painelSaldos.add(criarPainelComLabel("Saldo Final:", lblSaldoFinal));
        painelSaldos.add(criarPainelComLabel("Poupança:", lblSaldoPoupanca));
        painelSaldos.add(criarPainelComLabel("Sugestão:", lblSugestaoAplicar));
        painelSaldos.add(criarPainelComLabel("Segura:", lblSugestaoSegura));
        painelSaldos.add(criarPainelComLabel("Alerta:", lblAlerta));
        painelSaldos.add(new JPanel());
        painelSaldos.add(criarPainelComLabel("Menor Saldo:", lblMenorSaldoFuturo));
        painelSaldos.add(criarPainelComLabel("Data:", lblDataMenorSaldo));
        painelSaldos.add(new JPanel());

        painelCentro.add(painelSaldos, BorderLayout.NORTH);

        txtObservacoes = new JTextArea(5, 50);
        txtObservacoes.setFont(new Font("Arial", Font.PLAIN, 12));
        txtObservacoes.setEditable(false);
        txtObservacoes.setLineWrap(true);
        txtObservacoes.setWrapStyleWord(true);
        JScrollPane scrollObservacoes = new JScrollPane(txtObservacoes);
        scrollObservacoes.setBorder(BorderFactory.createTitledBorder("Observações e Sugestões"));

        JPanel painelTabelas = new JPanel(new GridLayout(1, 2, 10, 10));

        tabelaEntradas = new JTable(new DefaultTableModel(new Object[]{"Descrição", "Valor"}, 0));
        JScrollPane scrollEntradas = new JScrollPane(tabelaEntradas);
        scrollEntradas.setBorder(BorderFactory.createTitledBorder("Entradas do Dia"));

        tabelaSaidas = new JTable(new DefaultTableModel(new Object[]{"Descrição", "Valor"}, 0));
        JScrollPane scrollSaidas = new JScrollPane(tabelaSaidas);
        scrollSaidas.setBorder(BorderFactory.createTitledBorder("Saídas do Dia"));

        painelTabelas.add(scrollEntradas);
        painelTabelas.add(scrollSaidas);

        JPanel painelConteudoMeio = new JPanel(new BorderLayout(5, 5));
        painelConteudoMeio.add(scrollObservacoes, BorderLayout.NORTH);
        painelConteudoMeio.add(painelTabelas, BorderLayout.CENTER);

        painelCentro.add(painelConteudoMeio, BorderLayout.CENTER);
        
        return painelCentro;
    }
    
    private JPanel criarAbaInteligente() {
        JPanel painel = new JPanel(new BorderLayout(10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Painel superior: resumo
        JPanel painelTopo = new JPanel(new BorderLayout(5, 5));
        lblResumoSugestoes = new JLabel("Carregando sugestões...");
        lblResumoSugestoes.setFont(new Font("Arial", Font.BOLD, 13));
        lblResumoSugestoes.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        painelTopo.add(lblResumoSugestoes, BorderLayout.WEST);
        
        JButton btnVerPreferencias = new JButton("Ver Preferências Aprendidas");
        btnVerPreferencias.addActionListener(e -> {
            String resumo = controller.getResumoPreferenciasMotor();
            JOptionPane.showMessageDialog(this, resumo, "Preferências Aprendidas", JOptionPane.INFORMATION_MESSAGE);
        });
        painelTopo.add(btnVerPreferencias, BorderLayout.EAST);
        
        painel.add(painelTopo, BorderLayout.NORTH);
        
        // Tabela de sugestões
        String[] colunas = {
            "ID", "Documento", "Fornecedor", "Valor", "Vencimento",
            "Conta Preferencial", "Saldo Pref.", "Estratégia",
            "Conta Pagadora", "Modo", "Complemento", "Valor Comp.", "Score", "Justificativa"
        };
        
        modeloSugestoes = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Tabela apenas leitura
            }
            
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                // Column 3 (Valor) is Double; 6, 11, 12 are formatted Strings
                if (columnIndex == 3) {
                    return Double.class;
                }
                return String.class;
            }
        };
        
        tabelaSugestoes = new JTable(modeloSugestoes);
        tabelaSugestoes.setFont(new Font("Arial", Font.PLAIN, 11));
        tabelaSugestoes.setRowHeight(28);
        tabelaSugestoes.setAutoCreateRowSorter(true);
        tabelaSugestoes.getTableHeader().setReorderingAllowed(false);
        
        // Ajustar larguras das colunas
        tabelaSugestoes.getColumnModel().getColumn(0).setPreferredWidth(50);   // ID
        tabelaSugestoes.getColumnModel().getColumn(1).setPreferredWidth(120);  // Documento
        tabelaSugestoes.getColumnModel().getColumn(2).setPreferredWidth(180);  // Fornecedor
        tabelaSugestoes.getColumnModel().getColumn(3).setPreferredWidth(100);  // Valor
        tabelaSugestoes.getColumnModel().getColumn(4).setPreferredWidth(90);   // Vencimento
        tabelaSugestoes.getColumnModel().getColumn(5).setPreferredWidth(130);  // Conta Pref
        tabelaSugestoes.getColumnModel().getColumn(6).setPreferredWidth(100);  // Saldo Pref
        tabelaSugestoes.getColumnModel().getColumn(7).setPreferredWidth(180);  // Estratégia
        tabelaSugestoes.getColumnModel().getColumn(8).setPreferredWidth(130);  // Conta Pagadora
        tabelaSugestoes.getColumnModel().getColumn(9).setPreferredWidth(80);   // Modo
        tabelaSugestoes.getColumnModel().getColumn(10).setPreferredWidth(130); // Complemento
        tabelaSugestoes.getColumnModel().getColumn(11).setPreferredWidth(90);  // Valor Comp
        tabelaSugestoes.getColumnModel().getColumn(12).setPreferredWidth(50);  // Score
        tabelaSugestoes.getColumnModel().getColumn(13).setPreferredWidth(350); // Justificativa
        
        JScrollPane scrollTabela = new JScrollPane(tabelaSugestoes);
        scrollTabela.setBorder(BorderFactory.createTitledBorder("Sugestões de Liquidação do Dia"));
        painel.add(scrollTabela, BorderLayout.CENTER);
        
        // Painel inferior: botão Autorizar
        JPanel painelBaixo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        
        JButton btnAutorizar = new JButton("\u2705 Autorizar Selecionado");
        btnAutorizar.setFont(new Font("Arial", Font.BOLD, 13));
        btnAutorizar.setBackground(new Color(0, 150, 0));
        btnAutorizar.setForeground(Color.WHITE);
        btnAutorizar.setToolTipText("Registra o pagamento e atualiza o aprendizado do sistema");
        btnAutorizar.addActionListener(e -> acaoAutorizarPagamento());
        painelBaixo.add(btnAutorizar);
        
        JButton btnAutorizarTodos = new JButton("\u2705 Autorizar TODOS (Lote)");
        btnAutorizarTodos.setFont(new Font("Arial", Font.BOLD, 13));
        btnAutorizarTodos.setBackground(new Color(0, 120, 180));
        btnAutorizarTodos.setForeground(Color.WHITE);
        btnAutorizarTodos.setToolTipText("Autoriza todos os pagamentos sugeridos de uma vez");
        btnAutorizarTodos.addActionListener(e -> acaoAutorizarTodosPagamentos());
        painelBaixo.add(btnAutorizarTodos);
        
        JButton btnDetalhes = new JButton("\uD83D\uDCCA Ver Detalhes");
        btnDetalhes.addActionListener(e -> acaoVerDetalhes());
        painelBaixo.add(btnDetalhes);
        
        painel.add(painelBaixo, BorderLayout.SOUTH);
        
        return painel;
    }

    public void carregarDados() {
            String input = JOptionPane.showInputDialog(this, 
                    "Informe o valor da reserva fixa para hoje:", 
                    valorReservaAtual.toString());

            if (input != null && !input.trim().isEmpty()) {
                try {
                    valorReservaAtual = new BigDecimal(input.replace(",", "."));
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Valor inválido! Mantendo padrão de R$ " + valorReservaAtual);
                }
            } else if (input == null) {
                return;
            }

            new Thread(() -> {
                try {
                    Date dataHoje = new Date();
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                    String dataStr = sdf.format(dataHoje);
                    LocalDate dataLocal = LocalDate.now();

                    PainelDiarioController.RelatorioPainel rel = PainelDiarioController.gerarRelatorio(dataHoje, valorReservaAtual);
                    List<SugestaoLiquidacao> sugestoes = controller.gerarSugestoesInteligentes(dataLocal);

                    @SuppressWarnings("deprecation")
                    NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
                    Color corVerde = new Color(0, 120, 0);
                    Color corVermelho = new Color(180, 0, 0);

                    SwingUtilities.invokeLater(() -> {
                        // ===== ABA CLÁSSICA =====
                        lblSaldoInicial.setText(nf.format(rel.saldoInicial));
                        lblTotalEntradas.setText(nf.format(rel.totalEntradas()));
                        lblTotalSaidas.setText(nf.format(rel.totalSaidas().negate()));
                        lblSaldoFinal.setText(nf.format(rel.saldoFinalDia));

                        lblSaldoFinal.setForeground(rel.saldoFinalDia.compareTo(BigDecimal.ZERO) < 0 ? corVermelho : corVerde);

                        lblSaldoPoupanca.setText(nf.format(rel.saldoPoupanca));
                        lblSugestaoAplicar.setText(nf.format(rel.sugestaoAplicar));
                        lblSugestaoSegura.setText(nf.format(rel.sugestaoSeguraAplicar));

                        if (rel.sugestaoSeguraAplicar.compareTo(BigDecimal.ZERO) > 0) {
                            lblSugestaoSegura.setForeground(corVerde);
                            lblSugestaoAplicar.setForeground(corVerde);
                        } else {
                            lblSugestaoSegura.setForeground(corVermelho);
                            lblSugestaoAplicar.setForeground(corVermelho);
                        }

                        lblMenorSaldoFuturo.setText(nf.format(rel.menorSaldoProjetado));
                        lblDataMenorSaldo.setText(rel.dataMenorSaldo);

                        if (rel.alerta != null && !rel.alerta.isEmpty()) {
                            lblAlerta.setText(rel.alerta);
                            lblAlerta.setForeground(corVermelho);
                        } else {
                            lblAlerta.setText("Nenhum");
                            lblAlerta.setForeground(corVerde);
                        }

                        StringBuilder obs = new StringBuilder();
                        if (rel.saldoFinalDia.compareTo(BigDecimal.ZERO) > 0) {
                            obs.append("- Reserva fixa: ").append(nf.format(valorReservaAtual)).append("\n");
                            obs.append("- Margem necessária para fluxo futuro: ").append(nf.format(rel.saldoFinalDia.subtract(rel.menorSaldoProjetado))).append("\n");
                            obs.append("\n- SUGESTÃO DE APLICAÇÃO (Hoje): ").append(nf.format(rel.sugestaoAplicar)).append("\n");
                            obs.append("=> SUGESTÃO SEGURA (Olhando o Futuro): ").append(nf.format(rel.sugestaoSeguraAplicar)).append("\n");
                        } else {
                            obs.append("- Saldo Negativo detectado!\n");
                            obs.append("- Poupança disponível: ").append(nf.format(rel.saldoPoupanca)).append("\n");
                            obs.append("- SUGESTÃO: Resgate de ").append(nf.format(rel.sugestaoResgate)).append(" da Poupança.\n");
                        }
                        txtObservacoes.setText(obs.toString());

                        DefaultTableModel mEntradas = (DefaultTableModel) tabelaEntradas.getModel();
                        mEntradas.setRowCount(0);
                        for (PainelDiarioController.MovimentoSimples m : rel.entradas) {
                            mEntradas.addRow(new Object[]{m.descricao, nf.format(m.valor)});
                        }

                        DefaultTableModel mSaidas = (DefaultTableModel) tabelaSaidas.getModel();
                        mSaidas.setRowCount(0);
                        for (PainelDiarioController.MovimentoSimples m : rel.saidas) {
                            mSaidas.addRow(new Object[]{m.descricao, nf.format(m.valor)});
                        }

                        // ===== ABA INTELIGENTE =====
                        sugestoesAtuais = sugestoes;
                        modeloSugestoes.setRowCount(0);
                    
                        if (sugestoes.isEmpty()) {
                            lblResumoSugestoes.setText("\uD83D\uDCA1 Nenhuma sugestão para hoje - sem títulos a pagar vencidos ou a vencer.");
                        } else {
                                                    int totalPagar = 0;
                                                    double valorTotal = 0;
                                                    for (SugestaoLiquidacao s : sugestoes) {
                                                        valorTotal += s.getValorTitulo();
                                                        if (s.getEstrategia() != EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL) totalPagar++;

                                                        String contaPref = s.getContaPreferencialNome() != null ? s.getContaPreferencialNome() : "N/A";
                                                        double saldoPref = s.getSaldoContaPreferencial();
                                                        String contaPagadora = s.getContaPagadoraNome() != null ? s.getContaPagadoraNome() : "N/A";
                                                        String modo = s.getModoEfetivo() != null ? s.getModoEfetivo().name() : "N/A";
                                                        String complemento = s.getContaComplementoNome() != null ? s.getContaComplementoNome() : "N/A";
                                                        double valorComp = s.getValorComplemento();

                                                        modeloSugestoes.addRow(new Object[]{
                                                            s.getIdMovimento(),
                                                            s.getDocumento(),
                                                            s.getCliforNome(),
                                                            s.getValorTitulo(),
                                                            s.getDtVencimento().toString(),
                                                            contaPref,
                                                            nf.format(saldoPref),
                                                            s.getEstrategia() != null ? s.getEstrategia().getDescricao() : "N/A",
                                                            contaPagadora,
                                                            modo,
                                                            complemento,
                                                            valorComp > 0 ? nf.format(valorComp) : "-",
                                                            String.format("%.0f%%", s.getScoreConfianca() * 100),
                                                            s.getJustificativa()
                                                        });
                                                    }
                            lblResumoSugestoes.setText(String.format("\uD83D\uDCA1 %d sugestões geradas | %d para pagamento | Total: %s", 
                                sugestoes.size(), totalPagar, nf.format(valorTotal)));
                        }
                
                            setTitle("Painel DiÃ¡rio - " + dataStr);
                        });
                
                        } catch (Exception e) {
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(this, "Erro ao carregar dados: " + e.getMessage());
                            e.printStackTrace();
                        });
                        }
                        }).start();
                        }
    
                        private void jButtonFecharActionPerformed(java.awt.event.ActionEvent evt) {
                        if (telaPrincipal != null) {
                        telaPrincipal.setVisible(true);
                        }
                        dispose();
                        }
    
                        // ===== AÃ‡Ã•ES DA ABA INTELIGENTE =====
    
                        private void acaoAutorizarPagamento() {
                            int linha = tabelaSugestoes.getSelectedRow();
                            if (linha < 0) {
                                JOptionPane.showMessageDialog(this, "Selecione uma sugestão na tabela primeiro.");
                                return;
                            }
        
                            // Converter linha da view para modelo (com ordenação)
                            int linhaModelo = tabelaSugestoes.convertRowIndexToModel(linha);
                            SugestaoLiquidacao sugestao = sugestoesAtuais.get(linhaModelo);
        
                            if (sugestao.getEstrategia() == EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL) {
                                int confirm = JOptionPane.showConfirmDialog(this, 
                                    "Esta sugestão está marcada como SALDO INSUFICIENTE TOTAL.\nDeseja autorizar mesmo assim?",
                                    "Confirmação", JOptionPane.YES_NO_OPTION);
                                if (confirm != JOptionPane.YES_OPTION) return;
                            }
        
                            // Dialog para escolher modo de pagamento (igual jFIP)
                            ModoPagamento modoSugerido = sugestao.getModoEfetivo();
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
                            panel.add(new JLabel("Modo de pagamento para: " + sugestao.getDocumento() + " - " + sugestao.getCliforNome()));
                            panel.add(comboModo);
        
                            int result = JOptionPane.showConfirmDialog(this, panel,
                                "Confirmar autorização do pagamento?", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        
                            if (result != JOptionPane.OK_OPTION) return;
        
                            // Atualizar modo na sugestão antes de registrar
                            ModoPagamento modoEscolhido = (ModoPagamento) comboModo.getSelectedItem();
                            sugestao.setModoEfetivo(modoEscolhido);
        
                            // Registrar Decisão no motor de aprendizado
                            String usuario = System.getProperty("user.name", "Usuario");
                            controller.registrarDecisaoPagamento(sugestao, usuario);
        
                            // TODO: Aqui integrar com baixa real no banco (MovimentoDAO.baixaAutomatica)
                            // Por enquanto, feedback visual
                            JOptionPane.showMessageDialog(this, 
                                "Pagamento autorizado!\n\nDocumento: " + sugestao.getDocumento() + 
                                "\nFornecedor: " + sugestao.getCliforNome() +
                                "\nConta: " + (sugestao.getContaPagadoraNome() != null ? sugestao.getContaPagadoraNome() : "N/A") +
                                "\nModo: " + (sugestao.getModoEfetivo() != null ? sugestao.getModoEfetivo().name() : "N/A") +
                                "\nValor: " + sugestao.getValorTitulo() +
                                "\n\nDecisão registrada para aprendizado futuro.",
                                "Autorizado", JOptionPane.INFORMATION_MESSAGE);
        
                            // Recarregar para atualizar scores
                            carregarDados();
                        }
    
                        private void acaoAutorizarTodosPagamentos() {
                            if (sugestoesAtuais == null || sugestoesAtuais.isEmpty()) {
                                JOptionPane.showMessageDialog(this, "Nenhuma sugestão para autorizar.");
                                return;
                            }

                            // Dialog para escolher modo de pagamento padrão (igual jFIP)
                            ModoPagamento[] modos = ModoPagamento.values();
                            JComboBox<ModoPagamento> comboModo = new JComboBox<>(modos);
                            comboModo.setSelectedItem(ModoPagamento.PIX);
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
                            panel.add(new JLabel("Modo de pagamento padrão para todos os títulos:"));
                            panel.add(comboModo);

                            int result = JOptionPane.showConfirmDialog(this, panel,
                                    "Confirmar autorização de TODOS os pagamentos?", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);

                            if (result != JOptionPane.OK_OPTION) return;

                            ModoPagamento modoEscolhido = (ModoPagamento) comboModo.getSelectedItem();

                            int count = 0;
                            String usuario = System.getProperty("user.name", "Usuario");

                            for (SugestaoLiquidacao s : sugestoesAtuais) {
                                if (s.getEstrategia() != EstrategiaExecucao.SALDO_INSUFICIENTE_TOTAL) {
                                    s.setModoEfetivo(modoEscolhido);
                                    controller.registrarDecisaoPagamento(s, usuario);
                                    count++;
                                }
                            }

                            JOptionPane.showMessageDialog(this,
                                count + " pagamentos autorizados e registrados no histórico.\n" +
                                "SUGESTÕES SALDO INSUFICIENTE TOTAL foram ignoradas.",
                                "Lote Autorizado", JOptionPane.INFORMATION_MESSAGE);

                            carregarDados();
                        }
    
    private void acaoVerDetalhes() {
        int linha = tabelaSugestoes.getSelectedRow();
        if (linha < 0) {
            JOptionPane.showMessageDialog(this, "Selecione uma sugestão na tabela primeiro.");
            return;
        }
        
        int linhaModelo = tabelaSugestoes.convertRowIndexToModel(linha);
                SugestaoLiquidacao s = sugestoesAtuais.get(linhaModelo);

                StringBuilder detalhes = new StringBuilder();
                detalhes.append("=== DETALHES DA SUGESTÃO ===\n\n");
                detalhes.append("ID Movimento: ").append(s.getIdMovimento()).append("\n");
                detalhes.append("Documento: ").append(s.getDocumento()).append("\n");
                detalhes.append("Fornecedor: ").append(s.getCliforNome()).append("\n");
                detalhes.append("Valor Total: R$ ").append(String.format("%.2f", s.getValorTitulo())).append("\n");
                detalhes.append("Vencimento: ").append(s.getDtVencimento()).append("\n\n");

                detalhes.append("--- CONTA PREFERENCIAL ---\n");
                if (s.getContaPreferencialNome() != null) {
                    detalhes.append("Nome: ").append(s.getContaPreferencialNome()).append("\n");
                    detalhes.append("Saldo Atual: R$ ").append(String.format("%.2f", s.getSaldoContaPreferencial())).append("\n");
                } else {
                    detalhes.append("Não definida\n");
                }

                detalhes.append("\n--- EXECUÇÃO SUGERIDA ---\n");
                detalhes.append("Estratégia: ").append(s.getEstrategia() != null ? s.getEstrategia().getDescricao() : "N/A").append("\n");
                detalhes.append("Conta Pagadora: ").append(s.getContaPagadoraNome() != null ? s.getContaPagadoraNome() : "N/A").append("\n");
                detalhes.append("Modo Pagamento: ").append(s.getModoEfetivo() != null ? s.getModoEfetivo().name() : "N/A").append("\n");
                detalhes.append("Complemento: ").append(s.getContaComplementoNome() != null ? s.getContaComplementoNome() : "N/A").append("\n");
                detalhes.append("Valor Complemento: R$ ").append(String.format("%.2f", s.getValorComplemento())).append("\n\n");

                detalhes.append("Score Confiança: ").append(String.format("%.0f%%", s.getScoreConfianca() * 100)).append("\n");
                detalhes.append("\n--- JUSTIFICATIVA ---\n");
                detalhes.append(s.getJustificativa());
        
        JTextArea txt = new JTextArea(detalhes.toString());
        txt.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txt.setEditable(false);
        txt.setRows(25);
        txt.setColumns(60);
        
        JScrollPane scroll = new JScrollPane(txt);
        JOptionPane.showMessageDialog(this, scroll, "Detalhes da Sugestão", JOptionPane.INFORMATION_MESSAGE);
    }
}