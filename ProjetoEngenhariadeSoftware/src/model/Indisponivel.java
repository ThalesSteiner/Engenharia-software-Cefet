package model;

import java.time.LocalDate;

public class Indisponivel {
    public enum Tipo { MANUTENCAO, RESERVADO, DEVOLUCAO_PENDENTE, OUTRO }
    private final Tipo tipo;
    private final LocalDate data;

    public Indisponivel(Tipo tipo, LocalDate data) {
        this.tipo = tipo;
        this.data = data;
    }

    public Tipo getTipo() { return tipo; }
    public LocalDate getData() { return data; }
}
