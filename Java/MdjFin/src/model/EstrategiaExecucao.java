package model;

/**
 * EstratàƒàƒÃ‚Â‚à‚Ã‚Â©gia de execuàƒàƒÃ‚Â‚à‚Ã‚Â§àƒàƒÃ‚Â‚à‚Ã‚Â£o do pagamento.
 * Define como o sistema deve priorizar as contas na hora de sugerir/efetuar o pagamento.
 *
 * @author Carlos (Hermes)
 */
public enum EstrategiaExecucao {
    PREFERENCIAL_COBRE("Preferencial Cobre", 
        "Conta preferencial tem saldo suficiente à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” pagar nela", 
        1),
    OUTRA_CONTA_COBRE("Outra Conta Cobre", 
        "Preferencial sem saldo, mas outra conta cobre integral à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” pagar na outra", 
        2),
    PREFERENCIAL_PARCIAL_COMPLEMENTO("Preferencial Parcial + Complemento", 
        "Preferencial tem saldo parcial + outra conta cobre diferenàƒàƒÃ‚Â‚à‚Ã‚Â§a à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” transferir + pagar na preferencial", 
        3),
    PREFERENCIAL_PARCIAL_OUTRA_INTEGRAL("Preferencial Parcial + Outra Integral", 
        "Preferencial tem saldo parcial, outra cobre integral à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” pagar na outra (evita transferàƒàƒÃ‚Â‚à‚Ã‚Âªncia)", 
        4),
    SALDO_INSUFICIENTE_TOTAL("Saldo Insuficiente Total", 
        "Nenhuma conta tem saldo suficiente à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” ALERTA: provisionar recurso", 
        5),
    SEM_CONTA_PREFERENCIAL("Sem Conta Preferencial Definida", 
        "NàƒàƒÃ‚Â‚à‚Ã‚Â£o hàƒàƒÃ‚Â‚à‚Ã‚Â¡ preferàƒàƒÃ‚Â‚à‚Ã‚Âªncia cadastrada à¢àƒÃ‚Â‚à‚Ã‚Â€àƒÃ‚Â‚à‚Ã‚Â” sugerir conta com maior saldo livre", 
        6);

    private final String nome;
    private final String descricao;
    private final int prioridade; // menor = melhor

    EstrategiaExecucao(String nome, String descricao, int prioridade) {
        this.nome = nome;
        this.descricao = descricao;
        this.prioridade = prioridade;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public int getPrioridade() {
        return prioridade;
    }

    @Override
    public String toString() {
        return nome;
    }
}