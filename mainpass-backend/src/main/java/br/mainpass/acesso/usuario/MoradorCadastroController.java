
package br.mainpass.acesso.usuario;

import br.mainpass.acesso.usuario.dto.MoradorCadastroRequest;
import br.mainpass.acesso.usuario.dto.UsuarioResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/portaria/cadastro-morador")
@PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
public class MoradorCadastroController {

    private final UsuarioService service;

    public MoradorCadastroController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(
            @Valid @RequestBody MoradorCadastroRequest request) {

        return service.cadastrarMorador(request);
    }
}
