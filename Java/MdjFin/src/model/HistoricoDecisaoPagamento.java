package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro histàƒàƒÃ‚Â‚à‚Ã‚Â³rico de uma decisàƒàƒÃ‚Â‚à‚Ã‚Â£o de pagamento efetivada.
 * Usado para aprender preferàƒàƒÃ‚Â‚à‚Ã‚Âªncias do usuàƒàƒÃ‚Â‚à‚Ã‚Â¡rio e melhorar sugestàƒàƒÃ‚Â‚à‚Ã‚Âµes futuras.
 * FrequàƒàƒÃ‚Â‚à‚Ã‚Âªncia simples: conta quantas vezes cada combinaàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o (fornecedor + conta + modo) foi usada.
 *
 * @author Carlos (Hermes)
 */
public class HistoricoDecisaoPagamento {
    private int id;
    private int idMovimento;           // FK para tbmovimento
    private String documento;          // documento do tàƒàƒÃ‚Â‚à‚Ã‚Â­tulo
    private String cliforCodigo;       // càƒàƒÃ‚Â‚à‚Ã‚Â³digo do fornecedor/cliente
    private String cliforNome;         // nome do fornecedor/cliente
    private double valorPago;
    private LocalDate dtVencimento;
    private LocalDate dtPagamento;

    // DecisàƒàƒÃ‚Â‚à‚Ã‚Â£o efetivada
    private String contaPagadoraId;    // conta que pagou
    private String contaPagadoraNome;
    private ModoPagamento modoEfetivo; // modo usado
    private String contaComplementoId; // se houve transferàƒàƒÃ‚Â‚à‚Ã‚Âªncia
    private String contaComplementoNome;
    private double valorComplemento;
    private ModoPagamento modoComplemento;

    // Contexto da decisàƒàƒÃ‚Â‚à‚Ã‚Â£o
    private EstrategiaExecucao estrategiaUsada;
    private boolean foiSugestaoAutomatica; // true se veio do motor, false se manual
    private boolean usuarioAlterouSugestao; // true se usuàƒàƒÃ‚Â‚à‚Ã‚Â¡rio mudou a sugestàƒàƒÃ‚Â‚à‚Ã‚Â£o original

    // Metadados
    private LocalDateTime dataRegistro;
    private String usuarioResponsavel;

    public HistoricoDecisaoPagamento() {
        this.dataRegistro = LocalDateTime.now();
    }

    // Construtor principal
    public HistoricoDecisaoPagamento(int idMovimento, String documento, String cliforCodigo,
                                      String cliforNome, double valorPago, LocalDate dtVencimento,
                                      LocalDate dtPagamento, String contaPagadoraId,
                                      String contaPagadoraNome, ModoPagamento modoEfetivo,
                                      EstrategiaExecucao estrategiaUsada,
                                      boolean foiSugestaoAutomatica, String usuarioResponsavel) {
        this.idMovimento = idMovimento;
        this.documento = documento;
        this.cliforCodigo = cliforCodigo;
        this.cliforNome = cliforNome;
        this.valorPago = valorPago;
        this.dtVencimento = dtVencimento;
        this.dtPagamento = dtPagamento;
        this.contaPagadoraId = contaPagadoraId;
        this.contaPagadoraNome = contaPagadoraNome;
        this.modoEfetivo = modoEfetivo;
        this.estrategiaUsada = estrategiaUsada;
        this.foiSugestaoAutomatica = foiSugestaoAutomatica;
        this.usuarioResponsavel = usuarioResponsavel;
        this.dataRegistro = LocalDateTime.now();
    }

    // Getters e Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getIdMovimento() {
        return idMovimento;
    }

    public void setIdMovimento(int idMovimento) {
        this.idMovimento = idMovimento;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getCliforCodigo() {
        return cliforCodigo;
    }

    public void setCliforCodigo(String cliforCodigo) {
        this.cliforCodigo = cliforCodigo;
    }

    public String getCliforNome() {
        return cliforNome;
    }

    public void setCliforNome(String cliforNome) {
        this.cliforNome = cliforNome;
    }

    public double getValorPago() {
        return valorPago;
    }

    public void setValorPago(double valorPago) {
        this.valorPago = valorPago;
    }

    public LocalDate getDtVencimento() {
        return dtVencimento;
    }

    public void setDtVencimento(LocalDate dtVencimento) {
        this.dtVencimento = dtVencimento;
    }

    public LocalDate getDtPagamento() {
        return dtPagamento;
    }

    public void setDtPagamento(LocalDate dtPagamento) {
        this.dtPagamento = dtPagamento;
    }

    public String getContaPagadoraId() {
        return contaPagadoraId;
    }

    public void setContaPagadoraId(String contaPagadoraId) {
        this.contaPagadoraId = contaPagadoraId;
    }

    public String getContaPagadoraNome() {
        return contaPagadoraNome;
    }

    public void setContaPagadoraNome(String contaPagadoraNome) {
        this.contaPagadoraNome = contaPagadoraNome;
    }

    public ModoPagamento getModoEfetivo() {
        return modoEfetivo;
    }

    public void setModoEfetivo(ModoPagamento modoEfetivo) {
        this.modoEfetivo = modoEfetivo;
    }

    public String getContaComplementoId() {
        return contaComplementoId;
    }

    public void setContaComplementoId(String contaComplementoId) {
        this.contaComplementoId = contaComplementoId;
    }

    public String getContaComplementoNome() {
        return contaComplementoNome;
    }

    public void setContaComplementoNome(String contaComplementoNome) {
        this.contaComplementoNome = contaComplementoNome;
    }

    public double getValorComplemento() {
        return valorComplemento;
    }

    public void setValorComplemento(double valorComplemento) {
        this.valorComplemento = valorComplemento;
    }

    public ModoPagamento getModoComplemento() {
        return modoComplemento;
    }

    public void setModoComplemento(ModoPagamento modoComplemento) {
        this.modoComplemento = modoComplemento;
    }

    public EstrategiaExecucao getEstrategiaUsada() {
        return estrategiaUsada;
    }

    public void setEstrategiaUsada(EstrategiaExecucao estrategiaUsada) {
        this.estrategiaUsada = estrategiaUsada;
    }

    public boolean isFoiSugestaoAutomatica() {
        return foiSugestaoAutomatica;
    }

    public void setFoiSugestaoAutomatica(boolean foiSugestaoAutomatica) {
        this.foiSugestaoAutomatica = foiSugestaoAutomatica;
    }

    public boolean isUsuarioAlterouSugestao() {
        return usuarioAlterouSugestao;
    }

    public void setUsuarioAlterouSugestao(boolean usuarioAlterouSugestao) {
        this.usuarioAlterouSugestao = usuarioAlterouSugestao;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }

    public void setDataRegistro(LocalDateTime dataRegistro) {
        this.dataRegistro = dataRegistro;
    }

    public String getUsuarioResponsavel() {
        return usuarioResponsavel;
    }

    public void setUsuarioResponsavel(String usuarioResponsavel) {
        this.usuarioResponsavel = usuarioResponsavel;
    }

    /**
     * Chave composta para agrupamento de preferàƒàƒÃ‚Â‚à‚Ã‚Âªncias: fornecedor + conta pagadora + modo
     */
    public String getChavePreferencia() {
        return cliforCodigo + "|" + contaPagadoraId + "|" + (modoEfetivo != null ? modoEfetivo.getCodigo() : "");
    }

    /**
     * Chave para preferàƒàƒÃ‚Â‚à‚Ã‚Âªncia de complemento: conta origem + conta destino + modo
     */
    public String getChaveComplemento() {
        if (contaComplementoId == null || contaComplementoId.isEmpty()) {
            return "";
        }
        return contaComplementoId + "|" + contaPagadoraId + "|" + (modoComplemento != null ? modoComplemento.getCodigo() : "");
    }

    @Override
    public String toString() {
        return String.format("Hist[%s] %s àƒàƒÃ‚Â‚à‚Ã‚Â  %s via %s (R$ %,.2f) [%s]",
                dataRegistro.toLocalDate(),
                cliforNome,
                contaPagadoraNome,
                modoEfetivo != null ? modoEfetivo.getCodigo() : "-",
                valorPago,
                estrategiaUsada != null ? estrategiaUsada.getNome() : "-");
    }
}