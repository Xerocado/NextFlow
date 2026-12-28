package com.nextflow.lancamento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record LoteEntrada(@NotBlank @Size(max = 10000) String texto, @Positive Integer litrosPadrao) { }
