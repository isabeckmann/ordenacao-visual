package com.acme.ordenacaovisual;

public class ValidadorCenario {

    // Obrigatório + mínimo 5 caracteres
    public static String validarTitulo(String titulo) {
        if (titulo == null || titulo.trim().isEmpty()) {
            return "Informe o título.";
        }
        if (titulo.trim().length() < 5) {
            return "O título precisa ter pelo menos 5 caracteres.";
        }
        return null; // sem erro
    }
    
     // Obrigatório
    public static String validarAlgoritmo(String algoritmo) {
        if (algoritmo == null || algoritmo.trim().isEmpty()) {
            return "Selecione um algoritmo.";
        }
        return null;
    }
    
    public static String validarDificuldade(String dificuldade) {
        if (dificuldade == null || dificuldade.trim().isEmpty()) {
            return "Selecione uma dificuldade.";
        }
        return null;
    }
     // Obrigatório + 200 caracteres
    public static String validarDescricao(String descricao) {
        if (descricao == null || descricao.trim().isEmpty()) {
            return "Informe a descricao.";
        }
        if (descricao.trim().length() > 200) {
            return "A descrição pode ter no máximo 200 caracteres.";
        }
        return null; // sem erro
    }
    
    public static String validarEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "Informe o email.";
        }
        if (!email.trim().matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$")) {
            return "Informe um e-mail válido.";
        }
        return null; // sem erro
    }
    
    // Obrigatório + 5 a 50 números entre 1 e 300, separados por vírgula
    public static String validarValores(String valores) {
        if (valores == null || valores.trim().isEmpty()) {
            return "Informe a lista de valores.";
        }

        String[] partes = valores.split(",");
        
        if(partes.length < 5 || partes.length > 50 ){
            return "Informe entre 5 e 50 valores.";
        }
        for (String parte : partes) {
            int numero;
            try {
                numero = Integer.parseInt(parte.trim());
            } catch (NumberFormatException e) {
                return "Use apenas números inteiros separados por vírgula.";
            }
            if(numero < 1 || numero > 300){
            return "Os valores devem estar entre 1 e 300.";
            }
        }

        return null;
    }
}