package model;

/**
 * Enumeração das 6 estratégias de execução de pagamento do motor de sugestões.
 * Ordenadas por prioridade (1 = maior prioridade / preferencial).
 */
public enum EstrategiaExecucao {

    /** 1. Conta preferencial tem saldo suficiente à paga nela direto */
    PREFERENCIAL_COBRE(1, "Preferencial Cobre", 
        "Conta preferencial tem saldo livre para pagar o título integralmente"),

    /** 2. Preferencial sem saldo, outra conta cobre integral à paga na outra */
    OUTRA_CONTA_COBRE(2, "Outra Conta Cobre", 
        "Conta preferencial sem saldo; outra conta cobre o valor integral"),

    /** 3. Preferencial parcial + outra cobre diferença à transferir + pagar na preferencial */
    PREFERENCIAL_PARCIAL_COMPLEMENTO(3, "Preferencial Parcial + Complemento", 
        "Preferencial cobre parte; transfere diferença de outra conta e paga na preferencial"),

    /** 4. Preferencial parcial, outra cobre integral à paga na outra (evita transferência) */
    PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL(4, "Preferencial Parcial + Outra Integral", 
        "Preferencial cobre parte; outra conta paga integralmente (evita transferência)"),

    /** 5. Nenhuma conta cobre à ALERTA de saldo insuficiente total */
    SALDO_INSUFICIENTE_TOTAL(5, "Saldo Insuficiente Total", 
        "Nenhuma conta tem saldo suficiente para cobrir o título à requer atenção"),

    /** 6. Sem preferência definida à sugere conta com maior saldo livre */
    SEM_CONTA_PREFERENCIAL(6, "Sem Conta Preferencial", 
        "Sem preferência aprendida; sugere conta com maior saldo livre disponível");

    private final int prioridade;
    private final String nomeCurto;
    private final String descricao;

    EstrategiaExecucao(int prioridade, String nomeCurto, String descricao) {
        this.prioridade = prioridade;
        this.nomeCurto = nomeCurto;
        this.descricao = descricao;
    }

    public int getPrioridade() { return prioridade; }
    public String getNomeCurto() { return nomeCurto; }
    public String getDescricao() { return descricao; }

    public static EstrategiaExecucao fromPrioridade(int prioridade) {
        for (EstrategiaExecucao e : values()) {
            if (e.prioridade == prioridade) return e;
        }
        return SEM_CONTA_PREFERENCIAL;
    }

    @Override
    public String toString() { return nomeCurto; }
}