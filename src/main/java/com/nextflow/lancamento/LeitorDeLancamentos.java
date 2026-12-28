package com.nextflow.lancamento;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import com.nextflow.lancamento.ItemLido.Situacao;
import com.nextflow.lancamento.ItemLido.Tipo;

/**
 * Le o mesmo formato curto usado hoje por mensagem: "CLIENTE 200 DPG 28/12" e
 * "gasto combustivel 120,35 #TRANSPORTE". Nao adivinha: na duvida, devolve erro.
 */
final class LeitorDeLancamentos {
    static final int MAXIMO_LINHAS = 100;
    private static final Pattern DATA = Pattern.compile("(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?");
    private static final Pattern VALOR = Pattern.compile("(\\d{1,3}(\\.\\d{3})+|\\d{1,12})(,\\d{1,2})?");
    private static final Pattern LITROS = Pattern.compile("(\\d{1,9})[lL]");

    private LeitorDeLancamentos() { }

    static List<ItemLido> ler(String texto, Integer litrosPadrao, LocalDate hoje) {
        var itens = new ArrayList<ItemLido>();
        LocalDate dataDoBloco = hoje;
        var linhas = texto.split("\\R");
        for (int i = 0; i < linhas.length; i++) {
            var linha = linhas[i].strip();
            if (linha.isEmpty()) continue;
            var soData = data(linha, hoje);
            if (soData != null) { dataDoBloco = soData; continue; }
            if (itens.size() == MAXIMO_LINHAS)
                throw new IllegalArgumentException("Envie no maximo 100 lancamentos por vez.");
            itens.add(lerLinha(i + 1, linha, litrosPadrao, dataDoBloco, hoje));
        }
        if (itens.isEmpty()) throw new IllegalArgumentException("Escreva pelo menos um lancamento.");
        return itens;
    }

    private static ItemLido lerLinha(int numero, String linha, Integer litrosPadrao, LocalDate dataDoBloco, LocalDate hoje) {
        var partes = new ArrayList<>(Arrays.asList(linha.split("\\s+")));
        var data = dataDoBloco;
        var inicial = data(partes.getFirst(), hoje);
        if (inicial != null) { data = inicial; partes.removeFirst(); }
        boolean gasto = !partes.isEmpty() && partes.getFirst().equalsIgnoreCase("gasto");
        if (gasto) partes.removeFirst();
        var tipo = gasto ? Tipo.GASTO : Tipo.ENTREGA;

        String categoria = null;
        Integer litros = null;
        Situacao situacao = null;
        LocalDate previsao = null;
        var descricao = new ArrayList<String>();
        BigDecimal valor = null;
        String valorEscrito = null;
        // O valor e o ultimo numero da linha antes da situacao; o resto e descricao.
        for (var parte : partes) {
            var maiuscula = parte.toUpperCase(Locale.ROOT);
            var medida = LITROS.matcher(parte);
            if (gasto && parte.startsWith("#") && parte.length() > 1) { categoria = parte.substring(1); continue; }
            if (!gasto && medida.matches()) { litros = Integer.valueOf(medida.group(1)); continue; }
            if (!gasto && valor != null && situacao == null && List.of("PG", "PAGO", "DPG", "NPG").contains(maiuscula)) {
                situacao = maiuscula.equals("PAGO") ? Situacao.PG : Situacao.valueOf(maiuscula);
                continue;
            }
            if (valor != null && (gasto || situacao == Situacao.DPG) && DATA.matcher(parte).matches()) {
                var lida = data(parte, hoje);
                if (lida == null) return erro(numero, linha, tipo, "Data invalida: " + parte + ".");
                if (gasto) data = lida;
                else previsao = lida;
                continue;
            }
            if (situacao != null) return erro(numero, linha, tipo, "Texto sobrando depois da situacao.");
            // Se veio mais texto, o numero anterior fazia parte do nome (ex.: RUA 24 555/1).
            if (valor != null) { descricao.add(valorEscrito); valor = null; }
            if (VALOR.matcher(parte).matches()) {
                valor = new BigDecimal(parte.replace(".", "").replace(',', '.'));
                valorEscrito = parte;
                continue;
            }
            descricao.add(parte);
        }
        var nome = String.join(" ", descricao);
        if (valor == null) return erro(numero, linha, tipo, "Falta o valor. Use 200, 200,50 ou 1.200,50.");
        if (nome.isEmpty()) return erro(numero, linha, tipo, gasto ? "Falta a descricao do gasto." : "Falta o cliente.");
        if (nome.length() > 120 || (categoria != null && categoria.length() > 60))
            return erro(numero, linha, tipo, "Descricao ou categoria longa demais.");
        if (gasto) {
            if (valor.signum() == 0) return erro(numero, linha, tipo, "O gasto precisa ter valor maior que zero.");
            return new ItemLido(numero, linha, tipo, data, nome, valor, null, null, null, categoria, null);
        }
        if (situacao == null) situacao = Situacao.PG;
        if (litros == null) litros = litrosPadrao;
        if (litros == null || litros < 1) return erro(numero, linha, tipo, "Informe os litros (ex.: 10000L) ou os litros padrao.");
        if (previsao != null && previsao.isBefore(data)) previsao = previsao.plusYears(1);
        if (valor.signum() == 0) { situacao = null; previsao = null; }
        if (situacao == Situacao.PG && data.isAfter(hoje))
            return erro(numero, linha, tipo, "Entrega com data futura nao pode estar paga. Use NPG ou DPG.");
        return new ItemLido(numero, linha, tipo, data, nome, valor, litros, situacao, previsao, null, null);
    }

    private static ItemLido erro(int numero, String linha, Tipo tipo, String mensagem) {
        return new ItemLido(numero, linha, tipo, null, null, null, null, null, null, null, mensagem);
    }

    private static LocalDate data(String parte, LocalDate hoje) {
        var lida = DATA.matcher(parte);
        if (!lida.matches()) return null;
        try {
            int ano = lida.group(3) == null ? hoje.getYear() : Integer.parseInt(lida.group(3));
            return LocalDate.of(ano, Integer.parseInt(lida.group(2)), Integer.parseInt(lida.group(1)));
        } catch (DateTimeException exception) {
            return null;
        }
    }
}
