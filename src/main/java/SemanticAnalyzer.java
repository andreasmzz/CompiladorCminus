/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author marco
 */


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SemanticAnalyzer {

    private SymbolTable tabela;
    private List<String> erros;
    private Map<String, String> tiposFuncoes;

    public SemanticAnalyzer() {
        tabela = new SymbolTable();
        erros = new ArrayList<>();
        tiposFuncoes = new HashMap<>();
    }

    public void analisar(AstNode raiz) {

        tabela = new SymbolTable();
        erros.clear();
        tiposFuncoes.clear();

        if (raiz == null) {
            erros.add("Árvore sintática não encontrada.");
            return;
        }

        // Registra as declarações globais.
        AstNode declaracoesGlobais = encontrarFilho(raiz, "DeclList");

        if (declaracoesGlobais != null) {
            registrarDeclaracoes(declaracoesGlobais);
        }

        // Registra os tipos de retorno das funções.
        AstNode procedures = encontrarFilho(raiz, "Procedures");

        if (procedures != null) {
            registrarTiposFuncoes(procedures);
            analisarProcedures(procedures);
        }
    }

    private AstNode encontrarFilho(AstNode no, String nome) {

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

    private void registrarTiposFuncoes(AstNode no) {

        if (no == null) {
            return;
        }

        if (no.getNome().startsWith("FunctionDecl:")) {

            String nomeFuncao = no.getNome()
                    .substring("FunctionDecl:".length()).trim();

            AstNode tipo = encontrarFilhoPorPrefixo(no, "Type:");

            if (tipo != null) {
                String tipoRetorno = tipo.getNome()
                        .substring("Type:".length()).trim();

                tiposFuncoes.put(nomeFuncao, tipoRetorno);
            }
        }

        for (AstNode filho : no.getFilhos()) {
            registrarTiposFuncoes(filho);
        }
    }

    private AstNode encontrarFilhoPorPrefixo(AstNode no, String prefixo) {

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

    private void analisarProcedures(AstNode no) {

        if (no == null) {
            return;
        }

        if (no.getNome().equals("ProcedureDecl")) {
            analisarFuncao(no);
            return;
        }

        for (AstNode filho : no.getFilhos()) {
            analisarProcedures(filho);
        }
    }

    private void analisarFuncao(AstNode funcao) {

        tabela.entrarEscopo();

        try {

            AstNode cabecalho = encontrarFilho(funcao, "ProcedureHead");
            AstNode corpo = encontrarFilho(funcao, "ProcedureBody");

            // Registra as declarações locais.
            if (cabecalho != null) {

                AstNode declaracoes = encontrarFilho(
                        cabecalho,
                        "DeclList"
                );

                if (declaracoes != null) {
                    registrarDeclaracoes(declaracoes);
                }
            }

            // Verifica os comandos.
            if (corpo != null) {
                verificarComandos(corpo);
            }

        } finally {
            tabela.sairEscopo();
        }
    }

    private void registrarDeclaracoes(AstNode no) {

        if (no == null) {
            return;
        }

        if (no.getNome().equals("DeclList")) {

            AstNode listaAnterior = null;
            AstNode tipo = null;
            AstNode identificadores = null;

            for (AstNode filho : no.getFilhos()) {

                if (filho.getNome().equals("DeclList")) {
                    listaAnterior = filho;

                } else if (filho.getNome().startsWith("Type:")) {
                    tipo = filho;

                } else if (filho.getNome().equals("IdentifierList")) {
                    identificadores = filho;
                }
            }

            if (listaAnterior != null) {
                registrarDeclaracoes(listaAnterior);
            }

            if (tipo != null && identificadores != null) {

                String tipoVariavel = tipo.getNome()
                        .substring("Type:".length()).trim();

                registrarIdentificadores(
                        identificadores,
                        tipoVariavel
                );
            }

            return;
        }

        for (AstNode filho : no.getFilhos()) {
            registrarDeclaracoes(filho);
        }
    }

    private void registrarIdentificadores(
            AstNode lista,
            String tipo) {

        for (AstNode filho : lista.getFilhos()) {

            String nome = filho.getNome();

            if (nome.startsWith("VariableDeclaration:")) {

                String identificador = nome
                        .substring("VariableDeclaration:".length())
                        .trim();

                declarar(
                        identificador,
                        tipo,
                        false,
                        0,
                        filho.getLinha()
                );

            } else if (nome.startsWith("ArrayDeclaration:")) {

                String declaracao = nome
                        .substring("ArrayDeclaration:".length())
                        .trim();

                Matcher matcher = Pattern.compile(
                        "([a-zA-Z][a-zA-Z0-9]*)\\[(\\d+)\\]"
                ).matcher(declaracao);

                if (matcher.matches()) {

                    String identificador = matcher.group(1);
                    int tamanho = Integer.parseInt(matcher.group(2));

                    declarar(
                            identificador,
                            tipo,
                            true,
                            tamanho,
                            filho.getLinha()
                    );

                } else {
                    erros.add(
                            "Declaração de vetor inválida: " + declaracao
                    );
                }

            } else {
                registrarIdentificadores(filho, tipo);
            }
        }
    }

    private void declarar(
            String nome,
            String tipo,
            boolean vetor,
            int tamanho,
            int linha) {

        VariableSymbol simbolo = new VariableSymbol(
                nome,
                tipo,
                vetor,
                tamanho,
                linha
        );

        if (!tabela.declarar(simbolo)) {
            erros.add(
                    "Identificador '" + nome
                    + "' já foi declarado na linha " + linha + "."
            );
        }
    }

    /*
     * Percorre os comandos da função atual.
     */
    private void verificarComandos(AstNode no) {

        if (no == null) {
            return;
        }

        String nome = no.getNome();

        // Ignora declarações.
        if (nome.equals("DeclList")
                || nome.equals("IdentifierList")
                || nome.startsWith("VariableDeclaration:")
                || nome.startsWith("ArrayDeclaration:")) {
            return;
        }

        // Atribuições.
        if (nome.equals("Assignment")) {
            verificarAtribuicao(no);
        }

        // Operações aritméticas, relacionais e lógicas.
        if (ehOperacao(nome)) {
            verificarOperacao(no);
        }

        // Utilização de variável simples.
        if (nome.startsWith("Variable:")) {
            verificarVariavel(no);
            return;
        }

        // Acesso a vetor.
        if (nome.startsWith("ArrayAccess:")) {
            verificarAcessoVetor(no);
        }

        // Chamada de função.
        if (nome.startsWith("FunctionCall:")) {
            verificarFuncao(no);
            return;
        }

        // Verifica condições de if e while.
        if (nome.equals("IfStatement")
                || nome.equals("WhileStatement")) {
            verificarCondicao(no);
        }

        for (AstNode filho : no.getFilhos()) {
            verificarComandos(filho);
        }
    }

    /*
     * Verifica compatibilidade de atribuição.
     */
    private void verificarAtribuicao(AstNode atribuicao) {

        List<AstNode> filhos = atribuicao.getFilhos();

        if (filhos.size() < 2) {
            return;
        }

        AstNode destino = filhos.get(0);
        AstNode expressao = filhos.get(1);

        String nome = extrairNomeVariavel(destino);

        if (nome == null) {
            return;
        }

        VariableSymbol simbolo = tabela.buscar(nome);

        if (simbolo == null) {
            return;
        }

        String tipoExpressao = inferirTipo(expressao);

        if (tipoExpressao == null) {
            return;
        }

        if (!tiposCompativeis(simbolo.getTipo(), tipoExpressao)) {

            erros.add(
                    "Atribuição incompatível na linha "
                    + atribuicao.getLinha()
                    + ": variável '" + simbolo.getNome()
                    + "' é do tipo " + simbolo.getTipo()
                    + ", mas recebeu uma expressão do tipo "
                    + tipoExpressao + "."
            );
        }
    }

    private void verificarVariavel(AstNode no) {
        buscarVariavel(no);
    }

    private VariableSymbol buscarVariavel(AstNode no) {

        String nome = extrairNomeVariavel(no);

        if (nome == null) {
            return null;
        }

        VariableSymbol simbolo = tabela.buscar(nome);

        if (simbolo == null) {
            erros.add(
                    "Variável '" + nome
                    + "' utilizada sem declaração na linha "
                    + no.getLinha() + "."
            );

            return null;
        }

        return simbolo;
    }

    /*
     * Verifica acesso a vetores.
     */
    private void verificarAcessoVetor(AstNode no) {

        String nome = extrairNomeVariavel(no);

        if (nome == null) {
            return;
        }

        VariableSymbol simbolo = tabela.buscar(nome);

        if (simbolo == null) {
            erros.add(
                    "Vetor '" + nome
                    + "' utilizado sem declaração na linha "
                    + no.getLinha() + "."
            );
            return;
        }

        if (!simbolo.isVetor()) {
            erros.add(
                    "Identificador '" + nome
                    + "' não é um vetor. Linha "
                    + no.getLinha() + "."
            );
        }

        if (!no.getFilhos().isEmpty()) {

            String tipoIndice = inferirTipo(no.getFilhos().get(0));

            if (tipoIndice != null && !tipoIndice.equals("int")) {
                erros.add(
                        "Índice do vetor '" + nome
                        + "' deve ser do tipo int. Linha "
                        + no.getLinha() + "."
                );
            }
        }
    }

    private void verificarFuncao(AstNode no) {

        String nome = no.getNome()
                .substring("FunctionCall:".length()).trim();

        if (!tiposFuncoes.containsKey(nome)) {
            erros.add(
                    "Função '" + nome
                    + "' utilizada sem declaração na linha "
                    + no.getLinha() + "."
            );
        }
    }

    private String extrairNomeVariavel(AstNode no) {

        if (no == null) {
            return null;
        }

        String nome = no.getNome();

        if (nome.startsWith("Variable:")) {
            return nome.substring("Variable:".length()).trim();
        }

        if (nome.startsWith("ArrayAccess:")) {
            return nome.substring("ArrayAccess:".length()).trim();
        }

        return null;
    }

    /*
     * Identifica os operadores presentes na AST.
     */
    private boolean ehOperacao(String nome) {

        switch (nome) {
            case "ADDITION":
            case "SUBTRACTION":
            case "MULTIPLICATION":
            case "DIVISION":
            case "EQUAL":
            case "NOT_EQUAL":
            case "LESS_EQUAL":
            case "LESS_THAN":
            case "GREATER_EQUAL":
            case "GREATER_THAN":
            case "AND":
            case "OR":
            case "NOT":
                return true;

            default:
                return false;
        }
    }

    private boolean ehOperacaoAritmetica(String nome) {

        return nome.equals("ADDITION")
                || nome.equals("SUBTRACTION")
                || nome.equals("MULTIPLICATION")
                || nome.equals("DIVISION");
    }

    private boolean ehOperacaoRelacional(String nome) {

        return nome.equals("EQUAL")
                || nome.equals("NOT_EQUAL")
                || nome.equals("LESS_EQUAL")
                || nome.equals("LESS_THAN")
                || nome.equals("GREATER_EQUAL")
                || nome.equals("GREATER_THAN");
    }

    private boolean ehOperacaoLogica(String nome) {

        return nome.equals("AND")
                || nome.equals("OR")
                || nome.equals("NOT");
    }

    private boolean tipoNumerico(String tipo) {

        return tipo != null
                && (tipo.equals("int") || tipo.equals("float"));
    }

    /*
     * Verifica a compatibilidade dos operandos.
     */
    private void verificarOperacao(AstNode no) {

        String nome = no.getNome();
        List<AstNode> filhos = no.getFilhos();

        if (filhos.isEmpty()) {
            return;
        }

        String tipoEsquerdo = inferirTipo(filhos.get(0));

        String tipoDireito = null;

        if (filhos.size() >= 2) {
            tipoDireito = inferirTipo(filhos.get(1));
        }

        // Operações aritméticas.
        if (ehOperacaoAritmetica(nome)) {

            if (tipoEsquerdo != null
                    && tipoDireito != null
                    && (!tipoNumerico(tipoEsquerdo)
                    || !tipoNumerico(tipoDireito))) {

                erros.add(
                        "Operação aritmética '" + nome
                        + "' exige operandos numéricos. Linha "
                        + no.getLinha() + "."
                );
            }

            return;
        }

        // Operações relacionais.
        if (ehOperacaoRelacional(nome)) {

            if (tipoEsquerdo != null
                    && tipoDireito != null
                    && (!tipoNumerico(tipoEsquerdo)
                    || !tipoNumerico(tipoDireito))) {

                erros.add(
                        "Operação relacional '" + nome
                        + "' exige operandos numéricos. Linha "
                        + no.getLinha() + "."
                );
            }

            return;
        }

        // Operação NOT.
        if (nome.equals("NOT")) {

            if (tipoEsquerdo != null
                    && !tipoEsquerdo.equals("boolean")) {

                erros.add(
                        "Operador NOT exige um operando boolean. Linha "
                        + no.getLinha() + "."
                );
            }

            return;
        }

        // Operações AND e OR.
        if (nome.equals("AND") || nome.equals("OR")) {

            if (tipoEsquerdo != null
                    && tipoDireito != null
                    && (!tipoEsquerdo.equals("boolean")
                    || !tipoDireito.equals("boolean"))) {

                erros.add(
                        "Operador '" + nome
                        + "' exige operandos booleanos. Linha "
                        + no.getLinha() + "."
                );
            }
        }
    }

    /*
     * Verifica o tipo de uma condição.
     *
     * São aceitos int, float e boolean como condições.
     * Isso permite condições numéricas, comuns em C-Minus.
     */
    private void verificarCondicao(AstNode no) {

        AstNode expressao = encontrarPrimeiraExpressao(no);

        if (expressao == null) {
            return;
        }

        String tipo = inferirTipo(expressao);

        if (tipo != null
                && !tipoNumerico(tipo)
                && !tipo.equals("boolean")) {

            erros.add(
                    "Tipo inválido na condição. Linha "
                    + expressao.getLinha() + "."
            );
        }
    }

    private AstNode encontrarPrimeiraExpressao(AstNode no) {

        if (no == null) {
            return null;
        }

        for (AstNode filho : no.getFilhos()) {

            if (ehNoExpressao(filho)) {
                return filho;
            }

            AstNode resultado = encontrarPrimeiraExpressao(filho);

            if (resultado != null) {
                return resultado;
            }
        }

        return null;
    }

    private boolean ehNoExpressao(AstNode no) {

        String nome = no.getNome();

        return nome.startsWith("Integer:")
                || nome.startsWith("Float:")
                || nome.startsWith("Variable:")
                || nome.startsWith("ArrayAccess:")
                || nome.startsWith("FunctionCall:")
                || nome.equals("ParenthesizedExpression")
                || ehOperacao(nome);
    }

    /*
     * Determina o tipo de uma expressão.
     */
    private String inferirTipo(AstNode no) {

        if (no == null) {
            return null;
        }

        String nome = no.getNome();
        List<AstNode> filhos = no.getFilhos();

        if (nome.startsWith("Integer:")) {
            return "int";
        }

        if (nome.startsWith("Float:")) {
            return "float";
        }

        if (nome.startsWith("Variable:")) {

            String identificador = extrairNomeVariavel(no);

            VariableSymbol simbolo = tabela.buscar(identificador);

            return simbolo == null ? null : simbolo.getTipo();
        }

        if (nome.startsWith("ArrayAccess:")) {

            String identificador = extrairNomeVariavel(no);

            VariableSymbol simbolo = tabela.buscar(identificador);

            return simbolo == null ? null : simbolo.getTipo();
        }

        if (nome.startsWith("FunctionCall:")) {

            String nomeFuncao = nome
                    .substring("FunctionCall:".length()).trim();

            return tiposFuncoes.get(nomeFuncao);
        }

        if (nome.equals("ParenthesizedExpression")) {

            if (filhos.size() == 1) {
                return inferirTipo(filhos.get(0));
            }

            return null;
        }

        // Operações aritméticas.
        if (ehOperacaoAritmetica(nome)) {

            if (filhos.size() < 2) {
                return null;
            }

            String tipoA = inferirTipo(filhos.get(0));
            String tipoB = inferirTipo(filhos.get(1));

            if (!tipoNumerico(tipoA) || !tipoNumerico(tipoB)) {
                return null;
            }

            if (tipoA.equals("float") || tipoB.equals("float")) {
                return "float";
            }

            return "int";
        }

        // Operações relacionais.
        if (ehOperacaoRelacional(nome)) {

            if (filhos.size() < 2) {
                return null;
            }

            String tipoA = inferirTipo(filhos.get(0));
            String tipoB = inferirTipo(filhos.get(1));

            if (!tipoNumerico(tipoA) || !tipoNumerico(tipoB)) {
                return null;
            }

            return "boolean";
        }

        // Operação NOT.
        if (nome.equals("NOT")) {

            if (filhos.size() != 1) {
                return null;
            }

            String tipo = inferirTipo(filhos.get(0));

            return "boolean".equals(tipo) ? "boolean" : null;
        }

        // Operações AND e OR.
        if (nome.equals("AND") || nome.equals("OR")) {

            if (filhos.size() < 2) {
                return null;
            }

            String tipoA = inferirTipo(filhos.get(0));
            String tipoB = inferirTipo(filhos.get(1));

            if ("boolean".equals(tipoA)
                    && "boolean".equals(tipoB)) {
                return "boolean";
            }

            return null;
        }

        // Nós intermediários com um único filho.
        if (filhos.size() == 1) {
            return inferirTipo(filhos.get(0));
        }

        return null;
    }

    /*
     * Compatibilidade entre o tipo de destino e o de origem.
     */
    private boolean tiposCompativeis(
            String tipoDestino,
            String tipoOrigem) {

        if (tipoDestino == null || tipoOrigem == null) {
            return false;
        }

        // float aceita int e float.
        if (tipoDestino.equals("float")) {
            return tipoOrigem.equals("int")
                    || tipoOrigem.equals("float");
        }

        // int aceita somente int.
        return tipoDestino.equals(tipoOrigem);
    }

    public SymbolTable getTabela() {
        return tabela;
    }

    public List<String> getErros() {
        return erros;
    }

    public boolean houveErroSemantico() {
        return !erros.isEmpty();
    }
}
