package br.mainpass.acesso.registro.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ValidarAcessoRequest(
        @NotBlank @Size(max = 512) String token,
        @NotNull @Positive Long ambienteId) {
}
