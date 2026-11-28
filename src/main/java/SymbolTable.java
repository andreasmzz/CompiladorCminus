/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author marco
 */

import java.util.*;

public class SymbolTable {

    private Deque<Map<String, VariableSymbol>> escopos;

    // Preserva todos os símbolos registrados para exibição.
    private List<VariableSymbol> todosSimbolos;

    public SymbolTable() {
        escopos = new ArrayDeque<>();
        todosSimbolos = new ArrayList<>();

        // Cria o escopo global.
        entrarEscopo();
    }

    public void entrarEscopo() {
        escopos.push(new LinkedHashMap<String, VariableSymbol>());
    }

    public void sairEscopo() {
        if (!escopos.isEmpty()) {
            escopos.pop();
        }
    }

    public boolean declarar(VariableSymbol simbolo) {

        if (escopos.isEmpty()) {
            return false;
        }

        Map<String, VariableSymbol> atual = escopos.peek();

        if (atual.containsKey(simbolo.getNome())) {
            return false;
        }

        atual.put(simbolo.getNome(), simbolo);

        // Guarda também para a tabela final.
        todosSimbolos.add(simbolo);

        return true;
    }

    public VariableSymbol buscar(String nome) {

        // Procura primeiro no escopo atual e depois nos externos.
        for (Map<String, VariableSymbol> escopo : escopos) {

            if (escopo.containsKey(nome)) {
                return escopo.get(nome);
            }
        }

        return null;
    }

    public boolean existeNoEscopoAtual(String nome) {

        if (escopos.isEmpty()) {
            return false;
        }

        return escopos.peek().containsKey(nome);
    }

    public int getNivelEscopo() {
        return escopos.size() - 1;
    }

    public List<VariableSymbol> getSimbolos() {
        return new ArrayList<>(todosSimbolos);
    }
}
