<?php
session_start();
require_once '../config/database.php';
require_once '../includes/functions.php';
requireAuth();
$title = 'Painel Diário';
include '../includes/header.php';

$db = Database::getInstance()->getConnection();

$hoje = date('Y-m-d');
$dataStr = $hoje;

// 1. SALDO INICIAL - Bancos + Caixa (via vsaldos - espelha Java VConsFlxCxDiario)
$stmtSaldo = $db->prepare("
    SELECT COALESCE(SUM(saldos),0) as saldo FROM vsaldos
    WHERE conta IN ('Bancos', 'Caixa')
");
$stmtSaldo->execute();
$saldoInicial = (float)$stmtSaldo->fetchColumn();

// 2. ENTRADAS DO DIA - Contas a Receber pendentes (via view_movimento com nome_C)
$stmtEntradas = $db->prepare("
    SELECT COALESCE(SUM(Valor),0) as total, 
           GROUP_CONCAT(CONCAT(documento, ' - ', Descr, ':', Valor) SEPARATOR '||') as detalhes
    FROM view_movimento 
    WHERE DATE(dtVcto) <= ? 
      AND Valor > 0 
      AND Prev <> 'F'
      AND dtApr IS NULL
      AND nome_C = 'Contas a Receber'
");
$stmtEntradas->execute([$dataStr]);
$rowEntradas = $stmtEntradas->fetch();
$totalEntradas = (float)$rowEntradas['total'];
$detalhesEntradas = $rowEntradas['detalhes'];

// 3. SAÍDAS DO DIA - Contas a Pagar pendentes + empréstimos (recurso 0079 / vrecurso 2.001.003)
$stmtSaidas = $db->prepare("
    SELECT COALESCE(SUM(ABS(Valor)),0) as total,
           GROUP_CONCAT(CONCAT(documento, ' - ', Descr, ':', Valor) SEPARATOR '||') as detalhes
    FROM view_movimento 
    WHERE DATE(dtVcto) <= ? 
      AND Valor < 0 
      AND Prev <> 'F'
      AND dtApr IS NULL
      AND (
          (nome_C = 'Contas a Pagar')
          OR (recurso = '0079' OR vrecurso = '2.001.003')
      )
      AND statusMov NOT IN ('PG', 'TD', 'SI')
");
$stmtSaidas->execute([$dataStr]);
$rowSaidas = $stmtSaidas->fetch();
$totalSaidas = (float)$rowSaidas['total'];
$detalhesSaidas = $rowSaidas['detalhes'];

// 4. SALDO FINAL DO DIA
$saldoFinalDia = $saldoInicial + $totalEntradas - $totalSaidas;

// 5. POUPANÇA - via vsaldos (conta = 'Conta Poupança')
$stmtPoup = $db->prepare("
    SELECT COALESCE(SUM(saldos),0) as saldo FROM vsaldos 
    WHERE conta = 'Conta Poupança'
");
$stmtPoup->execute();
$saldoPoupanca = (float)$stmtPoup->fetchColumn();

// 6. PROJEÇÃO FUTURA - menor saldo nos próximos 60 dias
// Espelha a PROJEÇÃO do fluxo_caixa.php (tbmovimento, mesmos filtros de vrecurso/recurso/statusMov)
$stmtFuturo = $db->prepare("
    SELECT DATE(dtVcto) as data, COALESCE(SUM(Valor),0) as total_dia
    FROM tbmovimento 
    WHERE DATE(dtVcto) > ? 
      AND DATE(dtVcto) <= DATE_ADD(?, INTERVAL 60 DAY)
      AND vrecurso IN ('1.001.001', '1.001.002', '1.002.001', '1.003.001', '2.001.002', '2.001.003', '2.001.004')
      AND recurso <> '0080'
      AND statusMov = ''
    GROUP BY DATE(dtVcto) 
    ORDER BY DATE(dtVcto) ASC 
");
$stmtFuturo->execute([$dataStr, $dataStr]);
$saldoAcumulado = $saldoFinalDia;
$menorSaldoProjetado = $saldoAcumulado;
$dataMenorSaldo = $dataStr;

while ($row = $stmtFuturo->fetch()) {
    $saldoAcumulado += (float)$row['total_dia'];
    if ($saldoAcumulado < $menorSaldoProjetado) {
        $menorSaldoProjetado = $saldoAcumulado;
        $dataMenorSaldo = $row['data'];
    }
}

// 7. RESERVA FIXA (padrão 0, pode ser ajustado)
$valorReserva = 0.00;

// 8. SUGESTÕES
$sugestaoAplicar = 0;
$sugestaoSeguraAplicar = 0;
$sugestaoResgate = 0;
$alerta = '';

if ($saldoFinalDia > 0) {
    if ($saldoFinalDia > $valorReserva) {
        $sugestaoAplicar = $saldoFinalDia - $valorReserva;
    }
    
    $margemNecessaria = 0;
    if ($menorSaldoProjetado < $saldoFinalDia) {
        $margemNecessaria = $saldoFinalDia - $menorSaldoProjetado;
    }
    
    $totalRetencao = $valorReserva + $margemNecessaria;
    if ($saldoFinalDia > $totalRetencao) {
        $sugestaoSeguraAplicar = $saldoFinalDia - $totalRetencao;
    }
    
    if ($menorSaldoProjetado < 0) {
        $alerta = "Fluxo futuro indica queda para " . formatMoeda($menorSaldoProjetado) . " em " . formatData($dataMenorSaldo);
    } elseif ($sugestaoSeguraAplicar == 0) {
        $alerta = "Saldo projeto futuro requer toda a margem.";
    } else {
        $alerta = "Aplicar em Poupança: " . formatMoeda($sugestaoSeguraAplicar);
    }
} else {
    $sugestaoResgate = abs($saldoFinalDia);
    if ($sugestaoResgate > $saldoPoupanca) {
        $alerta = "SALDO INSUFICIENTE NA POUPANÇA! Sugestão: Tomar Empréstimo.";
    } else {
        $alerta = "Sugestão: Resgate de " . formatMoeda($sugestaoResgate) . " da Poupança.";
    }
}

// 9. MOVIMENTOS DE HOJE PARA TABELA (todos, sem filtro de nome_C)
$stmtMov = $db->prepare("
    SELECT dtVcto, documento, Descr, Valor, statusMov
    FROM view_movimento 
    WHERE DATE(dtVcto) = ? AND Prev <> 'F'
    ORDER BY dtVcto DESC
");
$stmtMov->execute([$dataStr]);
$movimentos = $stmtMov->fetchAll();

// 10. TOTAL MOVIMENTOS HOJE
$stmtTotal = $db->prepare("SELECT COUNT(*) as total FROM view_movimento WHERE DATE(dtVcto) = ? AND Prev <> 'F'");
$stmtTotal->execute([$dataStr]);
$total = (int)$stmtTotal->fetchColumn();
?>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h4 class="page-title mb-0"><i class="bi bi-speedometer-2"></i> Painel Diário</h4>
    <div class="text-muted">Data: <?= date('d/m/Y') ?></div>
</div>

<!-- CARDS DE SALDOS E TOTAIS -->
<div class="row mb-3">
    <div class="col-md-3">
        <div class="card bg-primary text-white">
            <div class="card-body">
                <div class="stat-label">Saldo Inicial</div>
                <div class="stat-value"><?= formatMoeda($saldoInicial) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-success text-white">
            <div class="card-body">
                <div class="stat-label">Total Entradas</div>
                <div class="stat-value"><?= formatMoeda($totalEntradas) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-danger text-white">
            <div class="card-body">
                <div class="stat-label">Total Saídas</div>
                <div class="stat-value"><?= formatMoeda($totalSaidas) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-<?= $saldoFinalDia >= 0 ? 'info' : 'warning' ?> text-white">
            <div class="card-body">
                <div class="stat-label">Saldo Final do Dia</div>
                <div class="stat-value"><?= formatMoeda($saldoFinalDia) ?></div>
            </div>
        </div>
    </div>
</div>

<div class="row mb-3">
    <div class="col-md-3">
        <div class="card bg-secondary text-white">
            <div class="card-body">
                <div class="stat-label">Poupança</div>
                <div class="stat-value"><?= formatMoeda($saldoPoupanca) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-<?= $sugestaoAplicar > 0 ? 'success' : 'secondary' ?> text-white">
            <div class="card-body">
                <div class="stat-label">Sugestão Aplicar</div>
                <div class="stat-value"><?= formatMoeda($sugestaoAplicar) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-<?= $sugestaoSeguraAplicar > 0 ? 'success' : 'secondary' ?> text-white">
            <div class="card-body">
                <div class="stat-label">Sugestão Segura</div>
                <div class="stat-value"><?= formatMoeda($sugestaoSeguraAplicar) ?></div>
            </div>
        </div>
    </div>
    <div class="col-md-3">
        <div class="card bg-<?= $menorSaldoProjetado < 0 ? 'danger' : 'info' ?> text-white">
            <div class="card-body">
                <div class="stat-label">Menor Saldo Projetado</div>
                <div class="stat-value"><?= formatMoeda($menorSaldoProjetado) ?></div>
                <small>em <?= formatData($dataMenorSaldo) ?></small>
            </div>
        </div>
    </div>
</div>

<!-- ALERTA -->
<?php if ($alerta): ?>
<div class="alert alert-<?= strpos($alerta, 'INSUFICIENTE') !== false || strpos($alerta, 'queda') !== false ? 'danger' : 'info' ?>">
    <i class="bi bi-exclamation-triangle"></i> <?= $alerta ?>
</div>
<?php endif; ?>

<!-- ENTRADAS E SAÍDAS DO DIA -->
<div class="row mb-3">
    <div class="col-md-6">
        <div class="card">
            <div class="card-header bg-success text-white"><i class="bi bi-arrow-down-circle"></i> Entradas do Dia (<?= formatMoeda($totalEntradas) ?>)</div>
            <div class="card-body p-0">
                <div class="table-responsive">
                    <table class="table table-sm mb-0">
                        <thead><tr><th>Descrição</th><th class="text-end">Valor</th></tr></thead>
                        <tbody>
                            <?php if ($detalhesEntradas): ?>
                                <?php foreach (explode('||', $detalhesEntradas) as $item): ?>
                                    <?php 
                                        $parts = explode(':', $item, 2);
                                        $desc = $parts[0];
                                        $val = $parts[1] ?? '0';
                                    ?>
                                    <tr class="table-success">
                                        <td><?= htmlspecialchars($desc) ?></td>
                                        <td class="text-end valor-positivo"><?= formatMoeda($val) ?></td>
                                    </tr>
                                <?php endforeach; ?>
                            <?php else: ?>
                                <tr><td colspan="2" class="text-center text-muted">Nenhuma entrada pendente</td></tr>
                            <?php endif; ?>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
    <div class="col-md-6">
        <div class="card">
            <div class="card-header bg-danger text-white"><i class="bi bi-arrow-up-circle"></i> Saídas do Dia (<?= formatMoeda($totalSaidas) ?>)</div>
            <div class="card-body p-0">
                <div class="table-responsive">
                    <table class="table table-sm mb-0">
                        <thead><tr><th>Descrição</th><th class="text-end">Valor</th></tr></thead>
                        <tbody>
                            <?php if ($detalhesSaidas): ?>
                                <?php foreach (explode('||', $detalhesSaidas) as $item): ?>
                                    <?php 
                                        $parts = explode(':', $item, 2);
                                        $desc = $parts[0];
                                        $val = $parts[1] ?? '0';
                                    ?>
                                    <tr class="table-danger">
                                        <td><?= htmlspecialchars($desc) ?></td>
                                        <td class="text-end valor-negativo"><?= formatMoeda(abs($val)) ?></td>
                                    </tr>
                                <?php endforeach; ?>
                            <?php else: ?>
                                <tr><td colspan="2" class="text-center text-muted">Nenhuma saída pendente</td></tr>
                            <?php endif; ?>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- MOVIMENTOS DE HOJE -->
<div class="card mt-3">
    <div class="card-header"><i class="bi bi-list"></i> Movimentos de Hoje (<?= $total ?>)</div>
    <div class="card-body">
        <div class="table-responsive">
            <table class="table table-sm">
                <thead>
                    <tr>
                        <th>Data</th>
                        <th>Documento</th>
                        <th>Descrição</th>
                        <th>Valor</th>
                        <th>Status</th>
                    </tr>
                </thead>
                <tbody>
                    <?php if ($movimentos): ?>
                        <?php foreach ($movimentos as $m): ?>
                        <tr class="<?= $m['Valor'] < 0 ? 'table-danger' : 'table-success' ?>">
                            <td><?= formatData($m['dtVcto']) ?></td>
                            <td><?= htmlspecialchars($m['documento']) ?></td>
                            <td><?= htmlspecialchars(mb_substr($m['Descr'], 0, 60)) ?></td>
                            <td class="text-end <?= $m['Valor'] < 0 ? 'valor-negativo' : 'valor-positivo' ?>">
                                <?= formatMoeda($m['Valor']) ?></td>
                            <td><?= statusBadge($m['statusMov']) ?></td>
                        </tr>
                        <?php endforeach; ?>
                    <?php else: ?>
                        <tr><td colspan="5" class="text-center text-muted">Nenhum movimento para hoje</td></tr>
                    <?php endif; ?>
                </tbody>
            </table>
        </div>
    </div>
</div>

<?php include '../includes/footer.php'; ?>
