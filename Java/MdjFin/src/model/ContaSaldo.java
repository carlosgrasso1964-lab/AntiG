package model;

import java.util.List;

/**
 * Representa o saldo consolidado de uma conta (recurso) para uso no Painel DiàƒàƒÃ‚Â‚à‚Ã‚Â¡rio.
 * Inclui saldo atual, limites, compromissos futuros e saldo livre projetado.
 *
 * @author Carlos (Hermes)
 */
public class ContaSaldo {
    private String codigo;           // càƒàƒÃ‚Â‚à‚Ã‚Â³digo do recurso (ex: "1.001.001")
    private String nomeBanco;        // nome do banco (ex: "Bradesco")
    private String agencia;          // agàƒàƒÃ‚Â‚à‚Ã‚Âªncia
    private String fluxo;            // fluxo: "E" entrada, "S" saàƒàƒÃ‚Â‚à‚Ã‚Â­da, "A" ambos
    private double limite;           // limite de cràƒàƒÃ‚Â‚à‚Ã‚Â©dito (se houver)
    private String grupoPrincipal;   // cod_Geral do gpprincipal
    private String nomeGrupo;        // nome_C do gpprincipal (ex: "Bancos", "Caixas")

    // Saldos calculados
    private double saldoAtual;           // saldo real atual (vsaldos)
    private double saldoProjetadoHoje;   // saldo + movimentos de hoje jàƒàƒÃ‚Â‚à‚Ã‚Â¡ considerados
    private double saldoLivreProjetado;  // saldo projetado - compromissos futuros (7 dias)
    private double totalCompromissos7dias; // soma de tàƒàƒÃ‚Â‚à‚Ã‚Â­tulos a vencer nos pràƒàƒÃ‚Â‚à‚Ã‚Â³ximos 7 dias
    private double totalRecebimentos7dias; // soma de tàƒàƒÃ‚Â‚à‚Ã‚Â­tulos a receber nos pràƒàƒÃ‚Â‚à‚Ã‚Â³ximos 7 dias

    // Lista de movimentos que compàƒàƒÃ‚Â‚à‚Ã‚Âµem o saldo (para drill-down)
    private List<SugestaoLiquidacao> sugestoesRelacionadas;

    // Metadados de preferàƒàƒÃ‚Â‚à‚Ã‚Âªncia aprendida
    private int vezesEscolhidaComoPagadora = 0;
    private int vezesEscolhidaComoComplemento = 0;
    private ModoPagamento modoMaisUsado = ModoPagamento.PIX;
    private double scoreConfiabilidade = 0.0; // 0.0 a 1.0

    public ContaSaldo() {
    }

    public ContaSaldo(String codigo, String nomeBanco, String agencia, String fluxo,
                       double limite, String grupoPrincipal, String nomeGrupo) {
        this.codigo = codigo;
        this.nomeBanco = nomeBanco;
        this.agencia = agencia;
        this.fluxo = fluxo;
        this.limite = limite;
        this.grupoPrincipal = grupoPrincipal;
        this.nomeGrupo = nomeGrupo;
    }

    // Getters e Setters
    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNomeBanco() {
        return nomeBanco;
    }

    public void setNomeBanco(String nomeBanco) {
        this.nomeBanco = nomeBanco;
    }

    public String getAgencia() {
        return agencia;
    }

    public void setAgencia(String agencia) {
        this.agencia = agencia;
    }

    public String getFluxo() {
        return fluxo;
    }

    public void setFluxo(String fluxo) {
        this.fluxo = fluxo;
    }

    public double getLimite() {
        return limite;
    }

    public void setLimite(double limite) {
        this.limite = limite;
    }

    public String getGrupoPrincipal() {
        return grupoPrincipal;
    }

    public void setGrupoPrincipal(String grupoPrincipal) {
        this.grupoPrincipal = grupoPrincipal;
    }

    public String getNomeGrupo() {
        return nomeGrupo;
    }

    public void setNomeGrupo(String nomeGrupo) {
        this.nomeGrupo = nomeGrupo;
    }

    public double getSaldoAtual() {
        return saldoAtual;
    }

    public void setSaldoAtual(double saldoAtual) {
        this.saldoAtual = saldoAtual;
    }

    public double getSaldoProjetadoHoje() {
        return saldoProjetadoHoje;
    }

    public void setSaldoProjetadoHoje(double saldoProjetadoHoje) {
        this.saldoProjetadoHoje = saldoProjetadoHoje;
    }

    public double getSaldoLivreProjetado() {
        return saldoLivreProjetado;
    }

    public void setSaldoLivreProjetado(double saldoLivreProjetado) {
        this.saldoLivreProjetado = saldoLivreProjetado;
    }

    public double getTotalCompromissos7dias() {
        return totalCompromissos7dias;
    }

    public void setTotalCompromissos7dias(double totalCompromissos7dias) {
        this.totalCompromissos7dias = totalCompromissos7dias;
    }

    public double getTotalRecebimentos7dias() {
        return totalRecebimentos7dias;
    }

    public void setTotalRecebimentos7dias(double totalRecebimentos7dias) {
        this.totalRecebimentos7dias = totalRecebimentos7dias;
    }

    public List<SugestaoLiquidacao> getSugestoesRelacionadas() {
        return sugestoesRelacionadas;
    }

    public void setSugestoesRelacionadas(List<SugestaoLiquidacao> sugestoesRelacionadas) {
        this.sugestoesRelacionadas = sugestoesRelacionadas;
    }

    public int getVezesEscolhidaComoPagadora() {
        return vezesEscolhidaComoPagadora;
    }

    public void setVezesEscolhidaComoPagadora(int vezesEscolhidaComoPagadora) {
        this.vezesEscolhidaComoPagadora = vezesEscolhidaComoPagadora;
    }

    public int getVezesEscolhidaComoComplemento() {
        return vezesEscolhidaComoComplemento;
    }

    public void setVezesEscolhidaComoComplemento(int vezesEscolhidaComoComplemento) {
        this.vezesEscolhidaComoComplemento = vezesEscolhidaComoComplemento;
    }

    public ModoPagamento getModoMaisUsado() {
        return modoMaisUsado;
    }

    public void setModoMaisUsado(ModoPagamento modoMaisUsado) {
        this.modoMaisUsado = modoMaisUsado;
    }

    public double getScoreConfiabilidade() {
        return scoreConfiabilidade;
    }

    public void setScoreConfiabilidade(double scoreConfiabilidade) {
        this.scoreConfiabilidade = scoreConfiabilidade;
    }

    /**
     * Verifica se a conta pode cobrir um valor com SALDO REAL (nàƒàƒÃ‚Â‚à‚Ã‚Â£o considera limite de cràƒàƒÃ‚Â‚à‚Ã‚Â©dito).
     * Para considerar limite, use getDisponivelParaPagamento().
     */
    public boolean podeCobrir(double valor) {
            // valor pode ser negativo (pagamento) -> usar valor absoluto
            return saldoLivreProjetado >= Math.abs(valor) - 0.01; // toleràƒàƒÃ‚Â‚à‚Ã‚Â¢ncia de centavo
        }

    /**
     * Retorna o valor disponàƒàƒÃ‚Â‚à‚Ã‚Â­vel para pagamento (saldo livre projetado).
     * fluxo = 'S' significa participa do fluxo de caixa; 'N' = nàƒàƒÃ‚Â‚à‚Ã‚Â£o participa.
     * NàƒàƒÃ‚Â‚à‚Ã‚Â£o inclui limite de cràƒàƒÃ‚Â‚à‚Ã‚Â©dito (usa apenas saldo real).
     */
    public double getDisponivelParaPagamento() {
        return Math.max(0, saldoLivreProjetado);
    }

    /**
     * Nome de exibiàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o para UI: "Banco - AgàƒàƒÃ‚Â‚à‚Ã‚Âªncia (CàƒàƒÃ‚Â‚à‚Ã‚Â³digo)"
     */
    public String getNomeExibicao() {
        return String.format("%s - Ag %s (%s)", nomeBanco, agencia, codigo);
    }

    /**
     * Nome curto: "Banco (CàƒàƒÃ‚Â‚à‚Ã‚Â³digo)"
     */
    public String getNomeCurto() {
        return String.format("%s (%s)", nomeBanco, codigo);
    }

    @Override
    public String toString() {
        return getNomeExibicao() + " | Saldo Livre: R$ " + String.format("%,.2f", saldoLivreProjetado);
    }
}