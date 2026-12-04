
package br.mainpass.acesso.usuario.dto;

import jakarta.validation.constraints.*;

public record MoradorCadastroRequest(

        @NotBlank @Size(max = 120)
        String nome,

        @NotBlank @Email @Size(max = 160)
        String email,

        @NotBlank @Pattern(regexp = "\\d{11}")
        String cpf,

        @NotBlank @Size(max = 20)
        String telefone,

        @NotBlank @Size(max = 20)
        String bloco,

        @NotBlank @Size(max = 20)
        String unidade,

        @NotBlank @Size(min = 12, max = 72)
        String senha,

        @NotNull
        Boolean ativo

) {}
