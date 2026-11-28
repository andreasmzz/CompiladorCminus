/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author marco
 */

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class MIPSCodeGenerator {

    private StringBuilder dados;
    private StringBuilder codigo;

    private boolean[] registradores;
    
    private int contadorLabel = 0;
    
    private boolean[] registradoresFloat;

    private Map<String, String> tiposVariaveis;
    

    public MIPSCodeGenerator() {
        inicializar();
    }

    private void inicializar() {
        dados = new StringBuilder();
        codigo = new StringBuilder();
        registradores = new boolean[10];
        contadorLabel = 0;
        registradoresFloat = new boolean[10];
        tiposVariaveis = new HashMap<>();
    }

    public String gerar(AstNode raiz) {

        inicializar();

        AstNode procedures = encontrarNo(raiz, "Procedures");

        if (procedures == null) {
            throw new RuntimeException("Nenhuma função encontrada.");
        }

        AstNode main = encontrarFuncao(procedures, "main");

        if (main == null) {
            throw new RuntimeException("Função main não encontrada.");
        }

        AstNode cabecalho = encontrarNo(main, "ProcedureHead");
        AstNode corpo = encontrarNo(main, "ProcedureBody");

        if (cabecalho == null || corpo == null) {
            throw new RuntimeException("Estrutura da função main inválida.");
        }

        
        // Gera as declarações globais.
        AstNode declaracoesGlobais = encontrarNo(raiz, "DeclList");

        gerarDeclaracoes(declaracoesGlobais);

        // Gera as declarações locais da função main.
        AstNode declaracoesLocais = encontrarNo(cabecalho, "DeclList");

        gerarDeclaracoes(declaracoesLocais);

        // Gera o código da função.
        codigo.append(".text\n");
        codigo.append(".globl main\n\n");
        codigo.append("main:\n");

        gerarComandos(corpo);

        // Encerramento padrão caso não exista return.
        codigo.append("\n    li $v0, 10\n");
        codigo.append("    syscall\n");

        return ".data\n"
                + dados.toString()
                + "\n"
                + codigo.toString();
    }
    
    private String novoLabel(String prefixo) {
        return prefixo + contadorLabel++;
    }

    /*
     * Localiza um filho direto pelo nome.
     */
    private AstNode encontrarNo(AstNode no, String nome) {

        if (no == null) {
            return null;
        }

        for (AstNode filho : no.getFilhos()) {
            if (filho.getNome().equals(nome)) {
                return filho;
            }
        }

        return null;
    }

    /*
     * Localiza a declaração da função main.
     */
    private AstNode encontrarFuncao(AstNode no, String nome) {

        if (no == null) {
            return null;
        }

        if (no.getNome().equals("ProcedureDecl")) {

            AstNode cabecalho = encontrarNo(no, "ProcedureHead");

            if (cabecalho != null) {

                AstNode funcao = encontrarPrefixo(
                        cabecalho,
                        "FunctionDecl:"
                );

                if (funcao != null) {

                    String nomeFuncao = funcao.getNome()
                            .substring("FunctionDecl:".length())
                            .trim();

                    if (nomeFuncao.equals(nome)) {
                        return no;
                    }
                }
            }
        }

        for (AstNode filho : no.getFilhos()) {

            AstNode resultado = encontrarFuncao(filho, nome);

            if (resultado != null) {
                return resultado;
            }
        }

        return null;
    }

    private AstNode encontrarPrefixo(AstNode no, String prefixo) {

        if (no == null) {
            return null;
        }

        for (AstNode filho : no.getFilhos()) {

            if (filho.getNome().startsWith(prefixo)) {
                return filho;
            }
        }

        return null;
    }

    /*
     * Gera as declarações no segmento .data.
     */
    private void gerarDeclaracoes(AstNode no) {

        if (no == null || !no.getNome().equals("DeclList")) {
            return;
        }

        AstNode listaAnterior = encontrarNo(no, "DeclList");
        AstNode tipo = encontrarPrefixo(no, "Type:");
        AstNode identificadores = encontrarNo(no, "IdentifierList");

        gerarDeclaracoes(listaAnterior);

        if (tipo == null || identificadores == null) {
            return;
        }

        String tipoVariavel = tipo.getNome()
                .substring("Type:".length()).trim();

        if (!tipoVariavel.equals("int")
                && !tipoVariavel.equals("float")) {

            throw new RuntimeException(
                    "Tipo não suportado: " + tipoVariavel
            );
        }

        processarIdentificadores(identificadores, tipoVariavel);
    }

    private void processarIdentificadores(
            AstNode identificadores,
            String tipoVariavel) {

        if (identificadores == null) {
            return;
        }

        String nome = identificadores.getNome();

        if (nome.startsWith("VariableDeclaration:")) {

            String variavel = nome
                    .substring("VariableDeclaration:".length())
                    .trim();

            tiposVariaveis.put(variavel, tipoVariavel);

            if (tipoVariavel.equals("int")) {
                dados.append(variavel).append(": .word 0\n");
            } else {
                dados.append(variavel).append(": .float 0.0\n");
            }

            return;
        }

        if (nome.startsWith("ArrayDeclaration:")) {
            throw new RuntimeException(
                    "Vetores ainda não são suportados pelo gerador."
            );
        }

        for (AstNode filho : identificadores.getFilhos()) {
            processarIdentificadores(filho, tipoVariavel);
        }
    }
    /*
     * Percorre os comandos da função.
     */
    private void gerarComandos(AstNode no) {

        if (no == null) {
            return;
        }

        String nome = no.getNome();

        if (nome.equals("StatementList")) {

            for (AstNode filho : no.getFilhos()) {
                gerarComandos(filho);
            }

        } else if (nome.equals("Assignment")) {

            gerarAtribuicao(no);

        } else if (nome.equals("Write")) {

            gerarWrite(no);

        } else if (nome.equals("Read")) {
            
            gerarRead(no);
            
        } else if (nome.equals("Return")) {

            gerarReturn(no);

        } else if (nome.equals("If")) {
            gerarIf(no);

        } else if (nome.equals("IfElse")) {
            gerarIfElse(no);

        }else if (nome.equals("While")) {
            gerarWhile(no);

        } else {

            for (AstNode filho : no.getFilhos()) {
                gerarComandos(filho);
            }
        }
    }

    /*
     * Gera uma atribuição.
     */
    private void gerarAtribuicao(AstNode no) {

        List<AstNode> filhos = no.getFilhos();

        if (filhos.size() < 2) {
            return;
        }

        AstNode destino = filhos.get(0);
        AstNode expressao = filhos.get(1);

        String variavel = extrairNome(destino);

        if (variavel == null) {
            throw new RuntimeException("Destino de atribuição inválido.");
        }

        String tipoDestino = tiposVariaveis.get(variavel);

        if (tipoDestino == null) {
            throw new RuntimeException("Variável não declarada: " + variavel);
        }

        int registrador = gerarExpressao(expressao);

        if (tipoDestino.equals("float")) {

            registrador = converterParaFloat(registrador);

            codigo.append("    la $t9, ")
                .append(variavel)
                .append("\n");
            
            codigo.append("    s.s ")
                    .append(nomeRegistrador(registrador))
                    .append(", 0($t9)\n");

        } else {

            if (ehFloat(registrador)) {
                liberarRegistrador(registrador);

                throw new RuntimeException(
                        "Conversão de float para int não permitida."
                );
            }

            codigo.append("    sw ")
                    .append(nomeRegistrador(registrador))
                    .append(", ")
                    .append(variavel)
                    .append("\n");
        }

        liberarRegistrador(registrador);
    }

    /*
     * Gera expressões aritméticas.
     * Retorna o registrador que contém o resultado.
     */
    private int gerarExpressao(AstNode no) {

        if (no == null) {
            throw new RuntimeException("Expressão inválida.");
        }

        String nome = no.getNome();

        // Constante inteira.
        if (nome.startsWith("Integer:")) {

            String valor = nome
                    .substring("Integer:".length()).trim();

            int registrador = alocarRegistrador();

            codigo.append("    li ")
                    .append(nomeRegistrador(registrador))
                    .append(", ")
                    .append(valor)
                    .append("\n");

            return registrador;
        }
        
        // Constante float.
        if (nome.startsWith("Float:")) {

            String valor = nome
                    .substring("Float:".length()).trim();

            int registrador = alocarRegistradorFloat();
            
            String nomeConstante = "const_float_" + contadorLabel++;

            dados.append(nomeConstante)
                .append(": .float ")
                .append(valor)
                .append("\n");
            
            codigo.append("    la $t9, ")
                .append(nomeConstante)
                .append("\n");
            
            codigo.append("    l.s ")
                    .append(nomeRegistrador(registrador))
                    .append(", 0($t9)\n");

            return registrador;
        }

        // Variável.
        if (nome.startsWith("Variable:")) {

            String variavel = extrairNome(no);

            String tipo = tiposVariaveis.get(variavel);

            if (tipo == null) {
                throw new RuntimeException(
                        "Variável não encontrada: " + variavel
                );
            }

            if (tipo.equals("int")) {

                int registrador = alocarRegistrador();

                codigo.append("    lw ")
                        .append(nomeRegistrador(registrador))
                        .append(", ")
                        .append(variavel)
                        .append("\n");

                return registrador;

            } else {

                int registrador = alocarRegistradorFloat();

                codigo.append("    la $t9, ")
                    .append(variavel)
                    .append("\n");

              codigo.append("    l.s ")
                    .append(nomeRegistrador(registrador))
                    .append(", 0($t9)\n");

                return registrador;
            }
        }

        // Expressão entre parênteses.
        if (nome.equals("ParenthesizedExpression")) {

            return gerarExpressao(no.getFilhos().get(0));
        }

        // Operações aritméticas.
        if (nome.equals("ADDITION")
                || nome.equals("SUBTRACTION")
                || nome.equals("MULTIPLICATION")
                || nome.equals("DIVISION")) {

            return gerarOperacaoAritmetica(no);
        }
        
        if (nome.equals("EQUAL")
                || nome.equals("NOT_EQUAL")
                || nome.equals("LESS_THAN")
                || nome.equals("LESS_EQUAL")
                || nome.equals("GREATER_THAN")
                || nome.equals("GREATER_EQUAL")) {

            return gerarOperacaoRelacional(no);
        }
        
        if (nome.equals("NOT")) {
            return gerarOperacaoNot(no);
        }

        if (nome.equals("AND") || nome.equals("OR")) {
            return gerarOperacaoLogica(no);
        }

        throw new RuntimeException(
                "Expressão ainda não suportada: " + nome
        );
    }

    /*
     * Gera operações aritméticas.
     */
    private int gerarOperacaoAritmetica(AstNode no) {

        List<AstNode> filhos = no.getFilhos();

        if (filhos.size() < 2) {
            throw new RuntimeException("Operação incompleta.");
        }

        int esquerda = gerarExpressao(filhos.get(0));
        int direita = gerarExpressao(filhos.get(1));

        // Operação envolvendo float.
        if (ehFloat(esquerda) || ehFloat(direita)) {

            esquerda = converterParaFloat(esquerda);
            direita = converterParaFloat(direita);

            String regEsquerda = nomeRegistrador(esquerda);
            String regDireita = nomeRegistrador(direita);

            switch (no.getNome()) {

                case "ADDITION":
                    codigo.append("    add.s ")
                            .append(regEsquerda).append(", ")
                            .append(regEsquerda).append(", ")
                            .append(regDireita).append("\n");
                    break;

                case "SUBTRACTION":
                    codigo.append("    sub.s ")
                            .append(regEsquerda).append(", ")
                            .append(regEsquerda).append(", ")
                            .append(regDireita).append("\n");
                    break;

                case "MULTIPLICATION":
                    codigo.append("    mul.s ")
                            .append(regEsquerda).append(", ")
                            .append(regEsquerda).append(", ")
                            .append(regDireita).append("\n");
                    break;

                case "DIVISION":
                    codigo.append("    div.s ")
                            .append(regEsquerda).append(", ")
                            .append(regEsquerda).append(", ")
                            .append(regDireita).append("\n");
                    break;
            }

            liberarRegistrador(direita);

            return esquerda;
        }

        // Operações exclusivamente inteiras.
        String regEsquerda = nomeRegistrador(esquerda);
        String regDireita = nomeRegistrador(direita);

        switch (no.getNome()) {

            case "ADDITION":
                codigo.append("    add ")
                        .append(regEsquerda).append(", ")
                        .append(regEsquerda).append(", ")
                        .append(regDireita).append("\n");
                break;

            case "SUBTRACTION":
                codigo.append("    sub ")
                        .append(regEsquerda).append(", ")
                        .append(regEsquerda).append(", ")
                        .append(regDireita).append("\n");
                break;

            case "MULTIPLICATION":
                codigo.append("    mul ")
                        .append(regEsquerda).append(", ")
                        .append(regEsquerda).append(", ")
                        .append(regDireita).append("\n");
                break;

            case "DIVISION":
                codigo.append("    div ")
                        .append(regEsquerda).append(", ")
                        .append(regDireita).append("\n");

                codigo.append("    mflo ")
                        .append(regEsquerda).append("\n");
                break;
        }

        liberarRegistrador(direita);

        return esquerda;
    }

    /*
     * Gera impressão de um inteiro.
     */
    private void gerarWrite(AstNode no) {

        if (no.getFilhos().isEmpty()) {
            return;
        }

        AstNode expressao = no.getFilhos().get(0);

        int registrador = gerarExpressao(expressao);

        if (ehFloat(registrador)) {

            codigo.append("    mov.s $f12, ")
                    .append(nomeRegistrador(registrador))
                    .append("\n");

            codigo.append("    li $v0, 2\n");

        } else {

            codigo.append("    move $a0, ")
                    .append(nomeRegistrador(registrador))
                    .append("\n");

            codigo.append("    li $v0, 1\n");
        }

        codigo.append("    syscall\n");

        liberarRegistrador(registrador);
    }
    
    private void gerarRead(AstNode no) {

        if (no.getFilhos().isEmpty()) {
            return;
        }

        AstNode variavelNode = no.getFilhos().get(0);

        String variavel = extrairNome(variavelNode);

        String tipo = tiposVariaveis.get(variavel);

        if (tipo == null) {
            throw new RuntimeException(
                    "Variável não declarada: " + variavel
            );
        }

        if (tipo.equals("int")) {

            codigo.append("    li $v0, 5\n");
            codigo.append("    syscall\n");

            codigo.append("    sw $v0, ")
                    .append(variavel)
                    .append("\n");

        } else {

            codigo.append("    li $v0, 6\n");
            codigo.append("    syscall\n");

            codigo.append("    s.s $f0, ")
                    .append(variavel)
                    .append("\n");
        }
    }

    /*
     * Gera retorno da função main.
     */
    private void gerarReturn(AstNode no) {

        if (!no.getFilhos().isEmpty()) {

            int registrador = gerarExpressao(
                    no.getFilhos().get(0)
            );

            codigo.append("    move $a0, ")
                    .append(nomeRegistrador(registrador))
                    .append("\n");

            liberarRegistrador(registrador);

        } else {
            codigo.append("    move $a0, $zero\n");
        }

        // Serviço 17: encerra com código de retorno.
        codigo.append("    li $v0, 17\n");
        codigo.append("    syscall\n");
    }
    
    private void gerarIf(AstNode no) {
        AstNode testAndThen = no.getFilhos().get(0);

        AstNode test = testAndThen.getFilhos().get(0);
        AstNode corpo = testAndThen.getFilhos().get(1);

        AstNode expressao = test.getFilhos().get(0);

        String labelFim = novoLabel("L_if_fim_");

        int registrador = gerarExpressao(expressao);

        codigo.append("    beq ")
              .append(nomeRegistrador(registrador))
              .append(", $zero, ")
              .append(labelFim)
              .append("\n");

        liberarRegistrador(registrador);

        gerarComandos(corpo);

        codigo.append(labelFim).append(":\n");
    }
    
    private void gerarIfElse(AstNode no) {
        
        AstNode testAndThen = no.getFilhos().get(0);
        AstNode corpoElse = no.getFilhos().get(1);

        AstNode test = testAndThen.getFilhos().get(0);
        AstNode corpoIf = testAndThen.getFilhos().get(1);

        AstNode expressao = test.getFilhos().get(0);

        String labelElse = novoLabel("L_else_");
        String labelFim = novoLabel("L_if_fim_");

        int registrador = gerarExpressao(expressao);

        codigo.append("    beq ")
              .append(nomeRegistrador(registrador))
              .append(", $zero, ")
              .append(labelElse)
              .append("\n");

        liberarRegistrador(registrador);

        // Bloco verdadeiro
        gerarComandos(corpoIf);

        codigo.append("    j ")
              .append(labelFim)
              .append("\n");

        // Bloco else
        codigo.append(labelElse).append(":\n");

        gerarComandos(corpoElse);

        codigo.append(labelFim).append(":\n");
    }
    
    private int gerarOperacaoRelacional(AstNode no) {
        List<AstNode> filhos = no.getFilhos();

        if (filhos.size() < 2) {
            throw new RuntimeException("Comparação incompleta.");
        }

        int esquerda = gerarExpressao(filhos.get(0));
        int direita = gerarExpressao(filhos.get(1));

        // =================================================
        // COMPARAÇÃO ENTRE INTEIROS
        // =================================================

        if (!ehFloat(esquerda) && !ehFloat(direita)) {

            String regEsquerda = nomeRegistrador(esquerda);
            String regDireita = nomeRegistrador(direita);

            switch (no.getNome()) {

                case "EQUAL":
                    codigo.append("    seq ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                case "NOT_EQUAL":
                    codigo.append("    sne ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                case "LESS_THAN":
                    codigo.append("    slt ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                case "LESS_EQUAL":
                    codigo.append("    sle ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                case "GREATER_THAN":
                    codigo.append("    sgt ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                case "GREATER_EQUAL":
                    codigo.append("    sge ")
                          .append(regEsquerda).append(", ")
                          .append(regEsquerda).append(", ")
                          .append(regDireita).append("\n");
                    break;

                default:
                    throw new RuntimeException(
                        "Operador relacional desconhecido: " + no.getNome()
                    );
            }

            liberarRegistrador(direita);

            return esquerda;
        }

        // =================================================
        // COMPARAÇÃO COM FLOAT OU TIPOS MISTOS
        // =================================================

        // Resultado booleano será armazenado em registrador inteiro.
        int resultado = alocarRegistrador();
        String regResultado = nomeRegistrador(resultado);

        // Converte o operando inteiro para float, se necessário.
        esquerda = converterComparacaoParaFloat(esquerda);
        direita = converterComparacaoParaFloat(direita);

        String regEsquerda = nomeRegistrador(esquerda);
        String regDireita = nomeRegistrador(direita);

        String labelVerdadeiro = "rel_true_" + contadorLabel++;
        String labelFim = "rel_end_" + contadorLabel++;

        // Inicialmente, o resultado é falso.
        codigo.append("    li ")
              .append(regResultado).append(", 0\n");

        // Executa a comparação na FPU.
        switch (no.getNome()) {

            case "EQUAL":
                codigo.append("    c.eq.s ")
                      .append(regEsquerda).append(", ")
                      .append(regDireita).append("\n");
                codigo.append("    bc1t ")
                      .append(labelVerdadeiro).append("\n");
                break;

            case "NOT_EQUAL":
                codigo.append("    c.eq.s ")
                      .append(regEsquerda).append(", ")
                      .append(regDireita).append("\n");
                codigo.append("    bc1f ")
                      .append(labelVerdadeiro).append("\n");
                break;

            case "LESS_THAN":
                codigo.append("    c.lt.s ")
                      .append(regEsquerda).append(", ")
                      .append(regDireita).append("\n");
                codigo.append("    bc1t ")
                      .append(labelVerdadeiro).append("\n");
                break;

            case "LESS_EQUAL":
                codigo.append("    c.le.s ")
                      .append(regEsquerda).append(", ")
                      .append(regDireita).append("\n");
                codigo.append("    bc1t ")
                      .append(labelVerdadeiro).append("\n");
                break;

            case "GREATER_THAN":
                codigo.append("    c.lt.s ")
                      .append(regDireita).append(", ")
                      .append(regEsquerda).append("\n");
                codigo.append("    bc1t ")
                      .append(labelVerdadeiro).append("\n");
                break;

            case "GREATER_EQUAL":
                codigo.append("    c.le.s ")
                      .append(regDireita).append(", ")
                      .append(regEsquerda).append("\n");
                codigo.append("    bc1t ")
                      .append(labelVerdadeiro).append("\n");
                break;

            default:
                throw new RuntimeException(
                    "Operador relacional desconhecido: " + no.getNome()
                );
        }

        // Se a comparação for falsa, pula para o final.
        codigo.append("    nop\n");
        codigo.append("    j ").append(labelFim).append("\n");
        codigo.append("    nop\n");

        // Resultado verdadeiro.
        codigo.append(labelVerdadeiro).append(":\n");
        codigo.append("    li ").append(regResultado).append(", 1\n");

        codigo.append(labelFim).append(":\n");

        // Libera os registradores utilizados pelos operandos.
        liberarRegistrador(esquerda);
        liberarRegistrador(direita);

        return resultado;
    }
    
    private int converterComparacaoParaFloat(int registrador) {

        // Se já for float, não precisa converter.
        if (ehFloat(registrador)) {
            return registrador;
        }

        int convertido = alocarRegistradorFloat();

        String regInteiro = nomeRegistrador(registrador);
        String regFloat = nomeRegistrador(convertido);

        codigo.append("    mtc1 ")
              .append(regInteiro).append(", ")
              .append(regFloat).append("\n");

        codigo.append("    cvt.s.w ")
              .append(regFloat).append(", ")
              .append(regFloat).append("\n");

        liberarRegistrador(registrador);

        return convertido;
    }
    
    private void gerarWhile(AstNode no) {

        if (no.getFilhos().size() < 2) {
            throw new RuntimeException("Estrutura While inválida.");
        }

        AstNode condicao = no.getFilhos().get(0);
        AstNode corpo = no.getFilhos().get(1);

        String labelInicio = novoLabel("L_while_inicio_");
        String labelFim = novoLabel("L_while_fim_");

        // Início do laço
        codigo.append(labelInicio).append(":\n");

        // Avalia a condição
        int registrador = gerarExpressao(condicao);

        // Se a condição for falsa, sai do laço
        codigo.append("    beq ")
              .append(nomeRegistrador(registrador))
              .append(", $zero, ")
              .append(labelFim)
              .append("\n");

        liberarRegistrador(registrador);

        // Executa o corpo
        gerarComandos(corpo);

        // Retorna ao início
        codigo.append("    j ")
              .append(labelInicio)
              .append("\n");

        // Fim do laço
        codigo.append(labelFim).append(":\n");
    }
    
    private int gerarOperacaoNot(AstNode no) {

        if (no.getFilhos().isEmpty()) {
            throw new RuntimeException("Operação NOT incompleta.");
        }

        int registrador = gerarExpressao(no.getFilhos().get(0));

        codigo.append("    seq ")
              .append(nomeRegistrador(registrador))
              .append(", ")
              .append(nomeRegistrador(registrador))
              .append(", $zero\n");

        return registrador;
    }
    
    private int gerarOperacaoLogica(AstNode no) {

        if (no.getFilhos().size() < 2) {
            throw new RuntimeException("Operação lógica incompleta.");
        }

        AstNode esquerda = no.getFilhos().get(0);
        AstNode direita = no.getFilhos().get(1);

        int regEsquerda = gerarExpressao(esquerda);

        String nomeEsquerda = nomeRegistrador(regEsquerda);

        String labelFim = novoLabel("L_logico_fim_");
        String labelDesvio = novoLabel("L_logico_desvio_");

        if (no.getNome().equals("AND")) {

            // Se o primeiro operando for falso, o resultado é falso.
            codigo.append("    beq ")
                  .append(nomeEsquerda)
                  .append(", $zero, ")
                  .append(labelDesvio)
                  .append("\n");

            int regDireita = gerarExpressao(direita);

            // Normaliza o resultado para 0 ou 1.
            codigo.append("    sne ")
                  .append(nomeEsquerda)
                  .append(", ")
                  .append(nomeRegistrador(regDireita))
                  .append(", $zero\n");

            liberarRegistrador(regDireita);

            codigo.append("    j ")
                  .append(labelFim)
                  .append("\n");

            codigo.append(labelDesvio).append(":\n");

            codigo.append("    li ")
                  .append(nomeEsquerda)
                  .append(", 0\n");

        } else if (no.getNome().equals("OR")) {

            // Se o primeiro operando for verdadeiro, o resultado é verdadeiro.
            codigo.append("    bne ")
                  .append(nomeEsquerda)
                  .append(", $zero, ")
                  .append(labelDesvio)
                  .append("\n");

            int regDireita = gerarExpressao(direita);

            // Normaliza o resultado para 0 ou 1.
            codigo.append("    sne ")
                  .append(nomeEsquerda)
                  .append(", ")
                  .append(nomeRegistrador(regDireita))
                  .append(", $zero\n");

            liberarRegistrador(regDireita);

            codigo.append("    j ")
                  .append(labelFim)
                  .append("\n");

            codigo.append(labelDesvio).append(":\n");

            codigo.append("    li ")
                  .append(nomeEsquerda)
                  .append(", 1\n");
        }

        codigo.append(labelFim).append(":\n");

        return regEsquerda;
    }

    private String extrairNome(AstNode no) {

        if (no == null) {
            return null;
        }

        String nome = no.getNome();

        if (nome.startsWith("Variable:")) {
            return nome.substring("Variable:".length()).trim();
        }

        return null;
    }

    /*
     * Gerenciamento dos registradores temporários.
     */
    private int alocarRegistrador() {

        for (int i = 0; i < registradores.length; i++) {

            if (!registradores[i]) {
                registradores[i] = true;
                return i;
            }
        }

        throw new RuntimeException(
                "Quantidade de registradores temporários excedida."
        );
    }

    
    private int alocarRegistradorFloat() {

        for (int i = 0; i < registradoresFloat.length; i++) {

            if (!registradoresFloat[i]) {
                registradoresFloat[i] = true;

                return -(i + 1);
            }
        }

        throw new RuntimeException(
                "Quantidade de registradores float excedida."
        );
    }
    
    private boolean ehFloat(int registrador) {
        return registrador < 0;
    }
    
    private void liberarRegistrador(int registrador) {

        if (registrador < 0) {

            registradoresFloat[Math.abs(registrador) - 1] = false;

        } else {

            registradores[registrador] = false;
        }
    }

    private String nomeRegistrador(int indice) {

        if (indice < 0) {
            return "$f" + (Math.abs(indice) * 2);
        }

        return "$t" + indice;
    }
    
    private int converterParaFloat(int registrador) {

        if (ehFloat(registrador)) {
            return registrador;
        }

        int registradorFloat = alocarRegistradorFloat();

        codigo.append("    mtc1 ")
                .append(nomeRegistrador(registrador))
                .append(", ")
                .append(nomeRegistrador(registradorFloat))
                .append("\n");

        codigo.append("    cvt.s.w ")
                .append(nomeRegistrador(registradorFloat))
                .append(", ")
                .append(nomeRegistrador(registradorFloat))
                .append("\n");

        liberarRegistrador(registrador);

        return registradorFloat;
    }
}
