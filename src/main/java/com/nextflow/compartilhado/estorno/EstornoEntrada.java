package com.nextflow.compartilhado.estorno;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EstornoEntrada(@NotBlank @Size(max = 500) String motivo) { }
