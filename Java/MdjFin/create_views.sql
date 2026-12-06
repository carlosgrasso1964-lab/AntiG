-- view_mov
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_mov` AS 
SELECT 
    `tbmovimento`.`idMov` AS `idMov`,
    `tbmovimento`.`recurso` AS `recurso`,
    `tbmovimento`.`vrecurso` AS `vrecurso`,
    `tbmovimento`.`clifor` AS `clifor`,
    `tbmovimento`.`vCliFor` AS `vCliFor`,
    `tbmovimento`.`dtlancto` AS `dtlancto`,
    `tbmovimento`.`dtEmi` AS `dtEmi`,
    `tbmovimento`.`dtVcto` AS `dtVcto`,
    `tbmovimento`.`documento` AS `documento`,
    `tbmovimento`.`classif` AS `classif`,
    `tbmovimento`.`Descr` AS `Descr`,
    `tbmovimento`.`Valor` AS `Valor`,
    `tbmovimento`.`dtApr` AS `dtApr`,
    `tbmovimento`.`statusMov` AS `statusMov`,
    `tbmovimento`.`Prev` AS `Prev`,
    `gpprincipal`.`nome_P` AS `nome_P`,
    `gpprincipal`.`nome_S` AS `nome_S`,
    `gpprincipal`.`nome_C` AS `nome_C`,
    `tbrecursos`.`nomebco` AS `nomebcoR`,
    `tbrecursos`.`codigo` AS `codrecR`
FROM ((`tbmovimento` JOIN `gpprincipal` ON (`tbmovimento`.`vrecurso` = `gpprincipal`.`cod_Geral`)) 
     JOIN `tbrecursos` ON (`tbmovimento`.`recurso` = `tbrecursos`.`codigo`));

-- view_movimento
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `view_movimento` AS 
SELECT 
    `view_mov`.`idMov` AS `idMov`,
    `view_mov`.`recurso` AS `recurso`,
    `view_mov`.`vrecurso` AS `vrecurso`,
    `view_mov`.`clifor` AS `clifor`,
    `view_mov`.`vCliFor` AS `vCliFor`,
    `view_mov`.`dtlancto` AS `dtlancto`,
    `view_mov`.`dtEmi` AS `dtEmi`,
    `view_mov`.`dtVcto` AS `dtVcto`,
    `view_mov`.`documento` AS `documento`,
    `view_mov`.`classif` AS `classif`,
    `view_mov`.`Descr` AS `Descr`,
    `view_mov`.`Valor` AS `Valor`,
    `view_mov`.`dtApr` AS `dtApr`,
    `view_mov`.`statusMov` AS `statusMov`,
    `view_mov`.`Prev` AS `Prev`,
    `view_mov`.`nome_P` AS `nome_P`,
    `view_mov`.`nome_S` AS `nome_S`,
    `view_mov`.`nome_C` AS `nome_C`,
    `tbrecursos`.`nomebco` AS `nomebco`
FROM (`view_mov` JOIN `tbrecursos` ON (`view_mov`.`recurso` = `tbrecursos`.`codigo`));

-- vsaldos
CREATE ALGORITHM=UNDEFINED DEFINER=`root`@`localhost` SQL SECURITY DEFINER VIEW `vsaldos` AS 
SELECT 
    `sub`.`principal` AS `principal`,
    `sub`.`subprincipal` AS `subprincipal`,
    `sub`.`conta` AS `conta`,
    `sub`.`Fonte` AS `Fonte`,
    `sub`.`vrecurso` AS `vrecurso`,
    `sub`.`recurso` AS `recurso`,
    ROUND(SUM(`sub`.`saldos`), 2) AS `saldos`
FROM (
    SELECT 
        `vm`.`nome_P` AS `principal`,
        `vm`.`nome_S` AS `subprincipal`,
        (CASE 
            WHEN (UPPER(TRIM(`vm`.`nome_C`)) LIKE '%CONTAS % RECEBER%') THEN 'Contas a Receber'
            WHEN ((UPPER(TRIM(`vm`.`nomebco`)) = 'CONTAS A RECEBER') AND (UPPER(TRIM(`vm`.`nome_C`)) = 'BANCOS')) THEN 'Contas a Receber'
            ELSE TRIM(`vm`.`nome_C`) 
        END) AS `conta`,
        (CASE 
            WHEN (UPPER(TRIM(`vm`.`nomebco`)) = 'CONTAS A RECEBER') THEN 'CONTAS A RECEBER'
            WHEN (UPPER(TRIM(`vm`.`nome_C`)) LIKE '%CONTAS % RECEBER%') THEN 'CONTAS A RECEBER'
            ELSE TRIM(`vm`.`nomebco`) 
        END) AS `Fonte`,
        (CASE 
            WHEN (UPPER(TRIM(`vm`.`nome_C`)) LIKE '%CONTAS % RECEBER%') THEN '1.002.001'
            WHEN ((UPPER(TRIM(`vm`.`nomebco`)) = 'CONTAS A RECEBER') AND (UPPER(TRIM(`vm`.`nome_C`)) = 'BANCOS')) THEN '1.002.001'
            ELSE `vm`.`vrecurso` 
        END) AS `vrecurso`,
        `vm`.`recurso` AS `recurso`,
        `vm`.`Valor` AS `saldos`
    FROM `view_movimento` `vm`
    WHERE ((COALESCE(`vm`.`Prev`, '') <> 'F') 
        AND ((`vm`.`recurso` <> '0079') OR (`vm`.`vrecurso` <> '2.001.004'))
        AND ((`vm`.`recurso` <> '0079') OR (
            (`vm`.`recurso` = '0079') AND (`vm`.`vrecurso` = '2.001.002') 
            AND ((`vm`.`dtApr` IS NULL) OR (CAST(`vm`.`dtApr` AS CHAR CHARSET utf8mb4) = '') OR (`vm`.`dtApr` = '0000-00-00'))
            AND (`vm`.`Prev` = 'V')
        )))
) `sub`
WHERE (((`sub`.`conta` <> 'Bancos') OR (`sub`.`Fonte` <> 'CONTAS A RECEBER'))
    AND ((`sub`.`conta` NOT IN ('Bancos','Caixa','CartÃµes de Crédito','Empr.Obtidos Curto Prazo')) OR (`sub`.`Fonte` <> 'CONTAS A PAGAR')))
GROUP BY 
    `sub`.`principal`, `sub`.`subprincipal`, `sub`.`conta`, `sub`.`Fonte`, `sub`.`vrecurso`, `sub`.`recurso`
ORDER BY 
    CAST(SUBSTR(`sub`.`vrecurso`, 1, (LOCATE('.', `sub`.`vrecurso`) - 1)) AS UNSIGNED),
    CAST(SUBSTR(`sub`.`vrecurso`, (LOCATE('.', `sub`.`vrecurso`) + 1), ((LOCATE('.', `sub`.`vrecurso`, (LOCATE('.', `sub`.`vrecurso`) + 1)) - LOCATE('.', `sub`.`vrecurso`)) - 1)) AS UNSIGNED),
    CAST(SUBSTR(`sub`.`vrecurso`, (LOCATE('.', `sub`.`vrecurso`, (LOCATE('.', `sub`.`vrecurso`) + 1)) + 1)) AS UNSIGNED);