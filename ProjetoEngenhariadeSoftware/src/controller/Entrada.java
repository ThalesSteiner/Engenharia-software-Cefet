package controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import model.Carro;

public final class Entrada {
    public static final DateTimeFormatter DATA_BR =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Entrada() {
    }

    public static boolean vazio(String valor) {
        return valor == null || valor.trim().isEmpty();
    }

    public static String texto(String valor) {
        return vazio(valor) ? null : valor.trim();
    }

    public static String primeiro(String... valores) {
        for (String v : valores) {
            if (!vazio(v)) {
                return v.trim();
            }
        }
        return null;
    }

    public static String obrigatorio(String valor, String campo) {
        if (vazio(valor)) {
            throw new IllegalArgumentException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor.trim();
    }

    public static String digitos(String valor, String campo, int quantidade) {
        if (valor == null || !valor.matches("[0-9]{" + quantidade + "}")) {
            throw new IllegalArgumentException("\"" + campo + "\" deve conter exatamente "
                    + quantidade + " dígitos numéricos.");
        }
        return valor;
    }

    public static String codigoAlfanumerico(String valor, String campo, int quantidade) {
        if (valor == null || !valor.matches("[A-Za-z0-9]{" + quantidade + "}")) {
            throw new IllegalArgumentException("\"" + campo + "\" deve conter exatamente "
                    + quantidade + " caracteres alfanuméricos, sem espaços.");
        }
        return valor.toUpperCase(Locale.ROOT);
    }

    public static LocalDate data(String valor, String campo) {
        if (vazio(valor)) {
            return null;
        }
        String v = valor.trim();
        try {
            return v.contains("-") ? LocalDate.parse(v) : LocalDate.parse(v, DATA_BR);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida em \"" + campo + "\": use dd/mm/aaaa.");
        }
    }

    public static LocalDate dataObrigatoria(String valor, String campo) {
        return data(obrigatorio(valor, campo), campo);
    }

    public static int inteiro(String valor, String campo) {
        try {
            return Integer.parseInt(obrigatorio(valor, campo));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + campo + "\" deve ser um número inteiro.");
        }
    }

    public static double decimal(String valor, String campo) {
        try {
            return Double.parseDouble(obrigatorio(valor, campo).replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + campo + "\" deve ser um número.");
        }
    }

    public static Carro.Grupo grupo(String valor) {
        return enumValor(Carro.Grupo.class, valor, "Grupo");
    }

    public static <E extends Enum<E>> E enumValor(Class<E> tipo, String valor, String campo) {
        try {
            return Enum.valueOf(tipo, obrigatorio(valor, campo).toUpperCase());
        } catch (IllegalArgumentException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("O campo")) {
                throw e;
            }
            throw new IllegalArgumentException("Valor inválido em \"" + campo + "\": " + valor);
        }
    }

    public static String formatar(LocalDate data) {
        return data == null ? "" : data.format(DATA_BR);
    }

    public static String moeda(double valor) {
        return String.format("R$ %.2f", valor);
    }
}
