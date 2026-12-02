package model;

import java.math.BigDecimal;

/**
 * Representa o saldo consolidado de uma conta (recurso) para o motor de sugestões.
 * Inclui saldo atual, Débitos/creditos futuros projetados e saldo livre projetado.
 */
public class ContaSaldo {

    private final String codigo;
    private final String nomeExibicao;
    private final String nomeGrupo;
    private final String fluxo; // "E" entrada, "S" saÃ­da, "B" ambos
    private final BigDecimal limite; // para contas de Crédito
    private final ModoPagamento modoMaisUsado;

    // Saldos calculados
    private BigDecimal saldoAtual = BigDecimal.ZERO;
    private BigDecimal debitosFuturos = BigDecimal.ZERO;
    private BigDecimal creditosFuturos = BigDecimal.ZERO;
    private BigDecimal saldoLivreProjetado = BigDecimal.ZERO;

    public ContaSaldo(String codigo, String nomeExibicao, String nomeGrupo, String fluxo, BigDecimal limite, ModoPagamento modoMaisUsado) {
        this.codigo = codigo;
        this.nomeExibicao = nomeExibicao;
        this.nomeGrupo = nomeGrupo;
        this.fluxo = fluxo;
        this.limite = limite != null ? limite : BigDecimal.ZERO;
        this.modoMaisUsado = modoMaisUsado != null ? modoMaisUsado : ModoPagamento.PIX;
    }

    public String getCodigo() { return codigo; }
    public String getNomeExibicao() { return nomeExibicao; }
    public String getNomeGrupo() { return nomeGrupo; }
    public String getFluxo() { return fluxo; }
    public BigDecimal getLimite() { return limite; }
    public ModoPagamento getModoMaisUsado() { return modoMaisUsado; }

    public BigDecimal getSaldoAtual() { return saldoAtual; }
    public void setSaldoAtual(BigDecimal saldoAtual) { 
        this.saldoAtual = saldoAtual != null ? saldoAtual : BigDecimal.ZERO;
        recalcularSaldoLivre();
    }

    public BigDecimal getDebitosFuturos() { return debitosFuturos; }
    public void setDebitosFuturos(BigDecimal debitosFuturos) {
        this.debitosFuturos = debitosFuturos != null ? debitosFuturos : BigDecimal.ZERO;
        recalcularSaldoLivre();
    }

    public BigDecimal getCreditosFuturos() { return creditosFuturos; }
    public void setCreditosFuturos(BigDecimal creditosFuturos) {
        this.creditosFuturos = creditosFuturos != null ? creditosFuturos : BigDecimal.ZERO;
        recalcularSaldoLivre();
    }

    public BigDecimal getSaldoLivreProjetado() { return saldoLivreProjetado; }

    private void recalcularSaldoLivre() {
        // Para contas de saÃ­da (Bancos, Caixas): saldo livre = atual - Débitos futuros + Créditos futuros
        // Para contas de Crédito (limite): considera o limite disponível
        if ("S".equals(fluxo) || "B".equals(fluxo)) {
            saldoLivreProjetado = saldoAtual.subtract(debitosFuturos).add(creditosFuturos);
        } else if ("E".equals(fluxo)) {
            saldoLivreProjetado = saldoAtual.add(creditosFuturos).subtract(debitosFuturos);
        } else {
            saldoLivreProjetado = saldoAtual;
        }
        
        // Se tem limite de Crédito, adiciona o limite disponível
        if (limite.compareTo(BigDecimal.ZERO) > 0) {
            saldoLivreProjetado = saldoLivreProjetado.add(limite);
        }
    }

    /** Verifica se a conta pode cobrir um valor (considera saldo livre projetado) */
    public boolean podeCobrir(BigDecimal valor) {
        BigDecimal valorAbs = valor != null ? valor.abs() : BigDecimal.ZERO;
        return saldoLivreProjetado.compareTo(valorAbs) >= 0;
    }

    /** Verifica se a conta pode cobrir parcialmente um valor */
    public boolean podeCobrirParcial(BigDecimal valor) {
        BigDecimal valorAbs = valor != null ? valor.abs() : BigDecimal.ZERO;
        return saldoLivreProjetado.compareTo(valorAbs) > 0;
    }

    /** Retorna o valor que esta conta pode cobrir (até o valor pedido) */
    public BigDecimal valorDisponivelPara(BigDecimal valor) {
        if (podeCobrir(valor)) {
            return valor;
        }
        return saldoLivreProjetado.max(BigDecimal.ZERO);
    }

    @Override
    public String toString() {
        return String.format("%s (%s) - Saldo: %s | Livre: %s | Fluxo: %s", 
            nomeExibicao, codigo, saldoAtual, saldoLivreProjetado, fluxo);
    }
}